package com.studentscorner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.math.BigDecimal;
@Configuration class SeedData {
 @Bean CommandLineRunner data(Users users,Restaurants restaurants,Menus menus,PasswordEncoder encoder,@Value("${app.demo-mode:false}") boolean demo){return args->{if(!demo)return;
 if(users.findByEmailIgnoreCase("student@studentscorner.demo").isEmpty()){AppUser s=new AppUser();s.email="student@studentscorner.demo";s.displayName="Demo Student";s.passwordHash=encoder.encode("Student@123");s.role="STUDENT";s.demo=true;users.save(s);}
 AppUser owner=users.findByEmailIgnoreCase("restaurant@studentscorner.demo").orElseGet(()->{AppUser u=new AppUser();u.email="restaurant@studentscorner.demo";u.displayName="Demo Restaurant";u.passwordHash=encoder.encode("Restaurant@123");u.role="RESTAURANT";u.demo=true;return users.save(u);});
 if(!restaurants.findByDemoTrue().isEmpty())return;
 String[] names={"Campus Bites","Spice Junction","Dosa Point","Burger Street","Hyderabad Food Hub"};
 String[][] foods={{"Paneer Roll","Veg Sandwich","Masala Tea","French Fries","Fresh Juice"},{"Chicken Biryani","Veg Biryani","Fried Rice","Noodles","Paneer Roll"},{"Masala Dosa","Idli","Onion Dosa","Filter Coffee","Fresh Juice"},{"Chicken Burger","Veg Burger","French Fries","Cheese Sandwich","Fresh Juice"},{"Hyderabad Biryani","Veg Biryani","Chicken Fried Rice","Noodles","Tea"}};
 for(int i=0;i<names.length;i++){Restaurant r=new Restaurant();r.name=names[i];r.category=i==2?"South Indian":"Popular";r.owner=owner;r.demo=true;r.eta=(20+i*5)+" min";r.rating=4.1+i*.1;r=restaurants.save(r);
 for(int j=0;j<foods[i].length;j++){MenuItem m=new MenuItem();m.restaurant=r;m.name=foods[i][j];m.description="Freshly prepared kitchen favourite";m.category=j==4?"Drinks":"Meals";m.price=BigDecimal.valueOf(50+i*10+j*35);m.vegetarian=!foods[i][j].toLowerCase().contains("chicken")&&!foods[i][j].toLowerCase().contains("hyderabad");m.verified=true;menus.save(m);}}
 };}
}
