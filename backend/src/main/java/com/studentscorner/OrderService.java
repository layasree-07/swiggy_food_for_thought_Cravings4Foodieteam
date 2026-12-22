package com.studentscorner;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.math.*;import java.time.*;import java.util.*;
@Service class OrderService{
 private static final BigDecimal DELIVERY=new BigDecimal("20"),PLATFORM=new BigDecimal("5"),PACKAGING=new BigDecimal("10"),TAX=new BigDecimal("0.05"),HUNDRED=new BigDecimal("0.10"),MAX=new BigDecimal("30");
 private final Orders orders;private final Lines lines;private final Menus menus;private final Restaurants restaurants;private final Credits credits;private final Uses uses;
 OrderService(Orders o,Lines l,Menus m,Restaurants r,Credits c,Uses u){orders=o;lines=l;menus=m;restaurants=r;credits=c;uses=u;}
 record Pick(Long itemId,int quantity){}
 record Basket(Long restaurantId,List<Pick> items,boolean applyCredits){}
 record Bill(BigDecimal subtotal,BigDecimal deliveryFee,BigDecimal platformFee,BigDecimal packaging,BigDecimal tax,BigDecimal creditDiscount,BigDecimal finalPayable){}
 private record Checked(Restaurant restaurant,List<MenuItem> items,BigDecimal subtotal){}
 Checked check(Basket b){if(b==null||b.restaurantId()==null||b.items()==null||b.items().isEmpty()||b.items().size()>30)bad("Cart is empty or too large");
 Restaurant r=restaurants.findById(b.restaurantId()).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Restaurant not found"));
 BigDecimal sub=BigDecimal.ZERO;List<MenuItem> found=new ArrayList<>();Set<Long> ids=new HashSet<>();
 for(Pick p:b.items()){if(p==null||p.itemId()==null||p.quantity()<1||p.quantity()>20||!ids.add(p.itemId()))bad("Invalid cart quantities or duplicate items");
 MenuItem m=menus.findById(p.itemId()).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"Missing item"));
 if(!m.restaurant.id.equals(r.id)||!m.verified||!m.available)bad("Item unavailable or not verified");
 found.add(m);sub=sub.add(m.price.multiply(BigDecimal.valueOf(p.quantity())));
 }return new Checked(r,found,sub);}
 private static void bad(String s){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,s);}
 private BigDecimal balance(Long student){return credits.findByStudentIdOrderByIdDesc(student).stream().filter(c->c.expiresAt.isAfter(Instant.now())).map(c->c.remaining).reduce(BigDecimal.ZERO,BigDecimal::add);}
 private Bill bill(BigDecimal sub,BigDecimal credit){BigDecimal tax=sub.multiply(TAX).setScale(2,RoundingMode.HALF_UP);
 BigDecimal gross=sub.add(DELIVERY).add(PLATFORM).add(PACKAGING).add(tax);
 BigDecimal used=credit.min(sub).min(gross).max(BigDecimal.ZERO);
 return new Bill(sub,DELIVERY,PLATFORM,PACKAGING,tax,used,gross.subtract(used));}
 @Transactional(readOnly=true) Bill quote(AppUser student,Basket b){Checked c=check(b);return bill(c.subtotal,b.applyCredits()?balance(student.id):BigDecimal.ZERO);}
 @Transactional Map<String,Object> place(AppUser student,Basket basket){Checked c=check(basket);List<WalletCredit> eligible=basket.applyCredits()?credits.findByStudentIdAndRemainingGreaterThanOrderByIssuedAtAsc(student.id,BigDecimal.ZERO):List.of();
 BigDecimal available=eligible.stream().filter(x->x.expiresAt.isAfter(Instant.now())).map(x->x.remaining).reduce(BigDecimal.ZERO,BigDecimal::add);
 Bill b=bill(c.subtotal,available);FoodOrder o=new FoodOrder();o.student=student;o.restaurant=c.restaurant;o.subtotal=b.subtotal();o.deliveryFee=b.deliveryFee();o.platformFee=b.platformFee();o.packaging=b.packaging();o.tax=b.tax();o.creditUsed=b.creditDiscount();o.total=b.finalPayable();o=orders.save(o);
 for(int i=0;i<basket.items().size();i++){Pick p=basket.items().get(i);MenuItem m=c.items().get(i);OrderLine line=new OrderLine();line.order=o;line.itemName=m.name;line.unitPrice=m.price;line.quantity=p.quantity();lines.save(line);}
 BigDecimal left=b.creditDiscount();for(WalletCredit wc:eligible){if(left.signum()==0)break;if(!wc.expiresAt.isAfter(Instant.now()))continue;
 BigDecimal amount=wc.remaining.min(left);wc.remaining=wc.remaining.subtract(amount);credits.save(wc);CreditUse use=new CreditUse();use.order=o;use.credit=wc;use.amount=amount;uses.save(use);left=left.subtract(amount);}
 return Map.of("id",o.id,"status",o.status,"total",o.total,"eta",o.eta,"bill",b); }
 FoodOrder ownedStudent(AppUser student,Long id){FoodOrder o=orders.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Order not found"));if(!o.student.id.equals(student.id))throw new ResponseStatusException(HttpStatus.FORBIDDEN);return o;}
 Map<String,Object> view(AppUser user,Long id){FoodOrder o=orders.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(!(o.student.id.equals(user.id)||(o.restaurant.owner!=null&&o.restaurant.owner.id.equals(user.id))))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
 return Map.of("id",o.id,"status",o.status,"restaurant",o.restaurant.name,"subtotal",o.subtotal,"total",o.total,"creditUsed",o.creditUsed,"eta",o.eta,"items",lines.findByOrderId(id).stream().map(l->Map.of("name",l.itemName,"qty",l.quantity,"price",l.unitPrice)).toList());}
 static BigDecimal reward(BigDecimal food){return food.multiply(HUNDRED).min(MAX).setScale(2,RoundingMode.HALF_UP);}
 @Transactional Map<String,Object> status(AppUser restaurantUser,Long id,String next,boolean demoDelayed){FoodOrder o=orders.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
 if(o.restaurant.owner==null||!o.restaurant.owner.id.equals(restaurantUser.id))throw new ResponseStatusException(HttpStatus.FORBIDDEN);
 List<String> steps=List.of("Order Confirmed","Preparing","Ready for Pickup","Out for Delivery","Delivered");int prev=steps.indexOf(o.status);int target=steps.indexOf(next);
 if(target!=prev+1 && !(demoDelayed&&target==4&&prev>=0&&prev<4))bad("Only the next status is allowed");
 if(demoDelayed&&!restaurantUser.demo)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Demo only");
 o.status=next;BigDecimal awarded=BigDecimal.ZERO;
 if("Delivered".equals(next)){o.deliveredAt=demoDelayed?o.eta.plusSeconds(30*60):Instant.now();
 if(o.deliveredAt.isAfter(o.eta.plusSeconds(15*60))&&!o.creditIssued&&credits.findBySourceOrderId(o.id).isEmpty()){
  WalletCredit c=new WalletCredit();c.sourceOrder=o;c.student=o.student;c.amount=reward(o.subtotal);c.remaining=c.amount;credits.save(c);o.creditIssued=true;awarded=c.amount;}}
 orders.save(o);return Map.of("id",o.id,"status",o.status,"creditEarned",awarded,"simulated",demoDelayed);}
 List<Map<String,Object>> studentHistory(AppUser u){return orders.findByStudentIdOrderByIdDesc(u.id).stream().map(o->Map.<String,Object>of("id",o.id,"restaurant",o.restaurant.name,"createdAt",o.createdAt,"status",o.status,"total",o.total)).toList();}
 List<Map<String,Object>> restaurantHistory(AppUser u){return restaurants.findByOwnerId(u.id).stream().flatMap(r->orders.findByRestaurantIdOrderByIdDesc(r.id).stream()).map(o->Map.<String,Object>of("id",o.id,"restaurant",o.restaurant.name,"status",o.status,"total",o.total,"student",o.student.displayName)).toList();}
 Map<String,Object> wallet(AppUser u){List<WalletCredit> c=credits.findByStudentIdOrderByIdDesc(u.id);return Map.of("balance",balance(u.id),"credits",c.stream().map(x->Map.of("id",x.id,"orderId",x.sourceOrder.id,"amount",x.amount,"remaining",x.remaining,"issuedAt",x.issuedAt,"expiresAt",x.expiresAt,"reason",x.reason)).toList());}
}
