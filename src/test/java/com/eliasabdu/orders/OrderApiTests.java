package com.eliasabdu.orders;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.hamcrest.Matchers.hasSize;
import org.springframework.test.web.servlet.MvcResult;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:orders-test;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.h2.console.enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class OrderApiTests {

    @Autowired
    private MockMvc mockMvc;

    private String createOrder() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/orders")
                .contentType("application/json")
                .content("{\"amount\":125.50}"))
            .andExpect(status().isCreated())
            .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.orderId");
    }

    @Test
    void createsOrderAndReturnsInitialProjection() throws Exception {
        mockMvc.perform(post("/api/orders")
                .contentType("application/json")
                .content("{\"amount\":125.50}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
            .andExpect(jsonPath("$.amount").value(125.50))
            .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void rejectsMissingOrNonPositiveAmount() throws Exception {
        mockMvc.perform(post("/api/orders")
                .contentType("application/json")
                .content("{}"))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/orders")
                .contentType("application/json")
                .content("{\"amount\":0}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void capturesPaymentAndShipsOrder() throws Exception {
        String orderId = createOrder();

        mockMvc.perform(post("/api/orders/{id}/capture-payment", orderId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PAID"))
            .andExpect(jsonPath("$.version").value(2));

        mockMvc.perform(post("/api/orders/{id}/ship", orderId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SHIPPED"))
            .andExpect(jsonPath("$.version").value(3));
    }

    @Test
    void rejectsInvalidLifecycleTransition() throws Exception {
        String orderId = createOrder();

        mockMvc.perform(post("/api/orders/{id}/ship", orderId))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/orders/{id}/capture-payment", orderId))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/orders/{id}/capture-payment", orderId))
            .andExpect(status().isConflict());
    }

    @Test
    void cancelsUnpaidOrderAndExposesEventHistory() throws Exception {
        String orderId = createOrder();

        mockMvc.perform(post("/api/orders/{id}/cancel", orderId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/orders/{id}/events", orderId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].eventType").value("ORDER_CREATED"))
            .andExpect(jsonPath("$[1].eventType").value("ORDER_CANCELLED"));
    }

    @Test
    void returnsNotFoundForUnknownOrder() throws Exception {
        mockMvc.perform(get("/api/orders/{id}", "missing-order"))
            .andExpect(status().isNotFound());
    }
}
