package com.studentscorner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.math.*;import java.nio.file.*;import java.time.*;import java.util.*;
@RestController @RequestMapping("/api") class ApiController {
 private final AuthService auth;private final Users users;private final Restaurants restaurants;private final Menus menus;private final Orders orders;private final OrderService orderService;
 @Value("${app.demo-mode:false}") boolean demo;
 @Value("${app.upload-dir:./uploads}") String uploadDir;
 ApiController(AuthService a,Users u,Restaurants r,Menus m,Orders o,OrderService s){auth=a;users=u;restaurants=r;menus=m;orders=o;orderService=s;}
 record Credentials(String email,String password){}
 record Register(String email,String password,String name){}
 record ItemInput(String name,String description,String category,BigDecimal price,boolean vegetarian,boolean available){}
 record StatusInput(String status,boolean simulateDelay){}
 record VerifyInput(boolean verified){}
 private static void invalid(String msg){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,msg);}
 private static Map<String,Object> restaurant(Restaurant r){return Map.of("id",r.id,"name",r.name,"category",r.category,"eta",r.eta,"rating",r.rating);}
 private static Map<String,Object> item(MenuItem m){Map<String,Object> a=new LinkedHashMap<>();a.put("id",m.id);a.put("restaurantId",m.restaurant.id);a.put("name",m.name);a.put("description",m.description);a.put("category",m.category);a.put("price",m.price);a.put("vegetarian",m.vegetarian);a.put("available",m.available);a.put("verified",m.verified);a.put("updatedAt",m.updatedAt);a.put("imagePath",m.imagePath);return a;}
 @PostMapping("/auth/login") Map<String,Object> login(@RequestBody Credentials c){return auth.login(c.email(),c.password());}
 @PostMapping("/auth/register") Map<String,Object> register(@RequestBody Register c){AppUser u=auth.create(c.email(),c.password(),c.name(),"STUDENT",false);return Map.of("id",u.id,"email",u.email,"role",u.role);}
 @GetMapping("/auth/me") Map<String,Object> me(){AppUser u=auth.current();return Map.of("name",u.displayName,"email",u.email,"role",u.role);}
 @PostMapping("/auth/logout") Map<String,String> logout(@RequestHeader(value="Authorization",required=false) String h){auth.logout(h);return Map.of("status","logged out");}
 @GetMapping("/restaurants") List<Map<String,Object>> list(){return restaurants.findAll().stream().map(ApiController::restaurant).toList();}
 @GetMapping("/restaurants/{id}/menu") List<Map<String,Object>> menu(@PathVariable Long id){return menus.findByRestaurantIdAndVerifiedTrue(id).stream().map(ApiController::item).toList();}
 private Restaurant own(Long id){AppUser u=auth.require("RESTAURANT");Restaurant r=restaurants.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(r.owner==null||!r.owner.id.equals(u.id))throw new ResponseStatusException(HttpStatus.FORBIDDEN);return r;}
 @GetMapping("/restaurant/my") List<Map<String,Object>> mine(){return restaurants.findByOwnerId(auth.require("RESTAURANT").id).stream().map(ApiController::restaurant).toList();}
 @GetMapping("/restaurant/{id}/menu") List<Map<String,Object>> management(@PathVariable Long id){own(id);return menus.findByRestaurantId(id).stream().map(ApiController::item).toList();}
 private void validate(ItemInput in){if(in==null||in.name()==null||in.name().isBlank()||in.name().length()>120||in.price()==null||in.price().compareTo(BigDecimal.ONE)<0||in.price().compareTo(new BigDecimal("10000"))>0||in.price().scale()>2)invalid("Valid name and price (₹1–₹10000) required");}
 @PostMapping("/restaurant/{id}/menu") Map<String,Object> add(@PathVariable Long id,@RequestBody ItemInput in){Restaurant r=own(id);validate(in);MenuItem m=new MenuItem();m.restaurant=r;apply(m,in);m.verified=false;return item(menus.save(m));}
 private void apply(MenuItem m,ItemInput in){m.name=in.name().trim();m.description=in.description()==null?"":in.description();m.category=in.category()==null?"Meals":in.category();m.price=in.price();m.vegetarian=in.vegetarian();m.available=in.available();m.updatedAt=Instant.now();}
 @PutMapping("/restaurant/{id}/menu/{itemId}") Map<String,Object> edit(@PathVariable Long id,@PathVariable Long itemId,@RequestBody ItemInput in){own(id);validate(in);MenuItem m=menus.findById(itemId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(!m.restaurant.id.equals(id))throw new ResponseStatusException(HttpStatus.FORBIDDEN);apply(m,in);m.verified=false;return item(menus.save(m));}
 @PostMapping("/restaurant/{id}/menu/{itemId}/verify") Map<String,Object> verify(@PathVariable Long id,@PathVariable Long itemId,@RequestBody VerifyInput in){own(id);MenuItem m=menus.findById(itemId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(!m.restaurant.id.equals(id))throw new ResponseStatusException(HttpStatus.FORBIDDEN);m.verified=in.verified();m.updatedAt=Instant.now();return item(menus.save(m));}
 @PostMapping(path="/restaurant/{id}/menu/upload",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) Map<String,String> upload(@PathVariable Long id,@RequestParam("image") MultipartFile image)throws java.io.IOException{
 own(id);if(image.isEmpty()||image.getSize()>3*1024*1024)invalid("Image must be 1–3MB");byte[] bytes=image.getBytes();boolean png=bytes.length>8&&bytes[0]==(byte)0x89&&bytes[1]==0x50&&bytes[2]==0x4e&&bytes[3]==0x47;boolean jpg=bytes.length>3&&(bytes[0]&255)==255&&(bytes[1]&255)==216&&(bytes[2]&255)==255;
 if(!png&&!jpg)invalid("Only PNG and JPEG images are allowed");Path base=Path.of(uploadDir).toAbsolutePath().normalize();Files.createDirectories(base);String name=UUID.randomUUID().toString()+(png?".png":".jpg");Files.write(base.resolve(name),bytes,StandardOpenOption.CREATE_NEW);return Map.of("savedFile",name,"notice","Manual verification is required; OCR is not implemented");}
 @PostMapping("/checkout/quote") OrderService.Bill quote(@RequestBody OrderService.Basket b){return orderService.quote(auth.require("STUDENT"),b);}
 @PostMapping("/orders") Map<String,Object> place(@RequestBody OrderService.Basket b){return orderService.place(auth.require("STUDENT"),b);}
 @GetMapping("/orders") List<Map<String,Object>> history(){return orderService.studentHistory(auth.require("STUDENT"));}
 @GetMapping("/orders/{id}") Map<String,Object> one(@PathVariable Long id){return orderService.view(auth.current(),id);}
 @GetMapping("/restaurant/orders") List<Map<String,Object>> incoming(){return orderService.restaurantHistory(auth.require("RESTAURANT"));}
 @PostMapping("/restaurant/orders/{id}/status") Map<String,Object> status(@PathVariable Long id,@RequestBody StatusInput in){if(in.simulateDelay()&&!demo)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Simulation disabled");return orderService.status(auth.require("RESTAURANT"),id,in.status(),in.simulateDelay());}
 @GetMapping("/wallet") Map<String,Object> wallet(){return orderService.wallet(auth.require("STUDENT"));}
 @GetMapping("/demo/enabled") Map<String,Boolean> demo(){return Map.of("enabled",demo);}
}
