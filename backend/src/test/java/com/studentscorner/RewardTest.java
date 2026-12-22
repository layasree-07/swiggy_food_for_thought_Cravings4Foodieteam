package com.studentscorner;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
class RewardTest {
 @Test void smallOrder(){assertEquals(0,new BigDecimal("20.00").compareTo(OrderService.reward(new BigDecimal("200.00"))));}
 @Test void capped(){assertEquals(0,new BigDecimal("30.00").compareTo(OrderService.reward(new BigDecimal("999.00"))));}
}
