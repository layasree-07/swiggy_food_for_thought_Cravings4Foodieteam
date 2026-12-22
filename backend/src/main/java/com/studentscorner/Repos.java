package com.studentscorner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.*;
interface Users extends JpaRepository<AppUser,Long>{Optional<AppUser> findByEmailIgnoreCase(String email);}
interface Tokens extends JpaRepository<SessionToken,String>{void deleteByUserId(Long id);}
interface Restaurants extends JpaRepository<Restaurant,Long>{List<Restaurant> findByOwnerId(Long id);List<Restaurant> findByDemoTrue();}
interface Menus extends JpaRepository<MenuItem,Long>{List<MenuItem> findByRestaurantIdAndVerifiedTrue(Long id);List<MenuItem> findByRestaurantId(Long id);}
interface Orders extends JpaRepository<FoodOrder,Long>{List<FoodOrder> findByStudentIdOrderByIdDesc(Long id);List<FoodOrder> findByRestaurantIdOrderByIdDesc(Long id);List<FoodOrder> findByStudentId(Long id);}
interface Lines extends JpaRepository<OrderLine,Long>{List<OrderLine> findByOrderId(Long id);void deleteByOrderId(Long id);}
interface Credits extends JpaRepository<WalletCredit,Long>{List<WalletCredit> findByStudentIdOrderByIdDesc(Long id);Optional<WalletCredit> findBySourceOrderId(Long id);
 @Lock(LockModeType.PESSIMISTIC_WRITE) List<WalletCredit> findByStudentIdAndRemainingGreaterThanOrderByIssuedAtAsc(Long id,java.math.BigDecimal min);}
interface Uses extends JpaRepository<CreditUse,Long>{List<CreditUse> findByOrderId(Long id);}
