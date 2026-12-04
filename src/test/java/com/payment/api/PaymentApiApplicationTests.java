
package com.payment.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "juntos-se-faz.api-token=test-token"
})
class PaymentApiApplicationTests {

    @Test
    void contextLoads() {
    }

}
