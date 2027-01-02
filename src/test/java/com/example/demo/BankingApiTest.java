package com.example.demo;

import com.example.demo.dao.AccountAccessor;
import com.example.demo.dao.TransactionAccessor;
import com.example.demo.dao.UserAccessor;
import com.example.demo.model.Account;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests for the banking API. Requests go through the full security filter chain,
 * the controllers and services, and an in-memory database built by the Flyway migration.
 */
@SpringBootTest
@AutoConfigureMockMvc
public class BankingApiTest {

    private static final String PASSWORD = "password123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserAccessor userAccessor;

    @Autowired
    private AccountAccessor accountAccessor;

    @Autowired
    private TransactionAccessor transactionAccessor;


    /**
     * Empties the database before each test. Children are deleted first because of the foreign keys.
     */
    @BeforeEach
    void clean() {
        transactionAccessor.deleteAll();
        accountAccessor.deleteAll();
        userAccessor.deleteAll();
    }


    // ---------------------------------------------------------------- registration and login

    @Test
    void registerThenViewOwnAccounts() throws Exception {
        register("alice").andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(get("/accounts").with(httpBasic("alice", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].balance").value(0));
    }


    @Test
    void registeringTheSameUsernameInDifferentCaseIsRejected() throws Exception {
        register("alice").andExpect(status().isCreated());
        register("Alice").andExpect(status().isConflict());
    }


    @Test
    void loginIsCaseInsensitiveForUsername() throws Exception {
        register("alice").andExpect(status().isCreated());

        mockMvc.perform(get("/accounts").with(httpBasic("ALICE", PASSWORD)))
                .andExpect(status().isOk());
    }


    @Test
    void shortPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username": "alice", "password": "short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.password").exists());
    }


    @Test
    void missingOrWrongCredentialsAreRejected() throws Exception {
        register("alice").andExpect(status().isCreated());

        mockMvc.perform(get("/accounts")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/accounts").with(httpBasic("alice", "wrong-password")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/accounts").with(httpBasic("nobody", PASSWORD)))
                .andExpect(status().isUnauthorized());
    }


    // ---------------------------------------------------------------- viewing accounts

    @Test
    void userCanViewOwnAccountById() throws Exception {
        register("alice").andExpect(status().isCreated());
        Long accountId = accountIdOf("alice");

        mockMvc.perform(get("/accounts/" + accountId).with(httpBasic("alice", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(accountId));
    }


    /**
     * Access control regression test: another logged-in user must not be able to read this account,
     * and must not be able to tell it exists.
     */
    @Test
    void userCannotViewAnotherUsersAccount() throws Exception {
        register("alice").andExpect(status().isCreated());
        register("bob").andExpect(status().isCreated());
        Long alicesAccount = accountIdOf("alice");

        mockMvc.perform(get("/accounts/" + alicesAccount).with(httpBasic("bob", PASSWORD)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Account not found"));
    }


    @Test
    void viewingAnAccountThatDoesNotExistGivesTheSameResponse() throws Exception {
        register("alice").andExpect(status().isCreated());

        mockMvc.perform(get("/accounts/999999").with(httpBasic("alice", PASSWORD)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Account not found"));
    }


    // ---------------------------------------------------------------- transfers

    @Test
    void successfulTransferMovesTheMoney() throws Exception {
        register("alice").andExpect(status().isCreated());
        register("bob").andExpect(status().isCreated());
        Long from = accountIdOf("alice");
        Long to = accountIdOf("bob");
        fund(from, "1000.00");

        transfer("alice", from, to, "250.50")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fromAccountId").value(from))
                .andExpect(jsonPath("$.toAccountId").value(to))
                .andExpect(jsonPath("$.amount").value(250.50));

        assertBalance(from, "749.50");
        assertBalance(to, "250.50");
        assertEquals(1, transactionAccessor.count());
    }


    @Test
    void transferWithInsufficientFundsIsRejectedAndChangesNothing() throws Exception {
        register("alice").andExpect(status().isCreated());
        register("bob").andExpect(status().isCreated());
        Long from = accountIdOf("alice");
        Long to = accountIdOf("bob");
        fund(from, "100.00");

        transfer("alice", from, to, "100.01")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.error").value("Insufficient funds"));

        assertBalance(from, "100.00");
        assertBalance(to, "0.00");
        assertEquals(0, transactionAccessor.count());
    }


    /**
     * Access control regression test: a user must not be able to move money out of someone else's account.
     */
    @Test
    void userCannotTransferFromAnotherUsersAccount() throws Exception {
        register("alice").andExpect(status().isCreated());
        register("bob").andExpect(status().isCreated());
        Long alicesAccount = accountIdOf("alice");
        Long bobsAccount = accountIdOf("bob");
        fund(alicesAccount, "500.00");

        transfer("bob", alicesAccount, bobsAccount, "100.00")
                .andExpect(status().isNotFound());

        assertBalance(alicesAccount, "500.00");
        assertBalance(bobsAccount, "0.00");
        assertEquals(0, transactionAccessor.count());
    }


    @Test
    void transferWithZeroOrNegativeAmountIsRejected() throws Exception {
        register("alice").andExpect(status().isCreated());
        register("bob").andExpect(status().isCreated());
        Long from = accountIdOf("alice");
        Long to = accountIdOf("bob");
        fund(from, "100.00");

        transfer("alice", from, to, "0.00").andExpect(status().isBadRequest());
        transfer("alice", from, to, "-50.00").andExpect(status().isBadRequest());

        assertBalance(from, "100.00");
        assertBalance(to, "0.00");
    }


    @Test
    void transferToTheSameAccountIsRejected() throws Exception {
        register("alice").andExpect(status().isCreated());
        Long account = accountIdOf("alice");
        fund(account, "100.00");

        transfer("alice", account, account, "10.00").andExpect(status().isBadRequest());

        assertBalance(account, "100.00");
    }


    @Test
    void transferToAMissingAccountIsRejectedAndChangesNothing() throws Exception {
        register("alice").andExpect(status().isCreated());
        Long from = accountIdOf("alice");
        fund(from, "100.00");

        transfer("alice", from, 999999L, "10.00").andExpect(status().isNotFound());

        assertBalance(from, "100.00");
        assertEquals(0, transactionAccessor.count());
    }


    @Test
    void transferWithoutCredentialsIsRejected() throws Exception {
        mockMvc.perform(post("/transfers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fromAccountId": 1, "toAccountId": 2, "amount": 10.00}
                                """))
                .andExpect(status().isUnauthorized());
    }


    // ---------------------------------------------------------------- transaction search

    @Test
    void searchMatchesDescriptionsIgnoringCase() throws Exception {
        register("alice").andExpect(status().isCreated());
        register("bob").andExpect(status().isCreated());
        Long from = accountIdOf("alice");
        Long to = accountIdOf("bob");
        fund(from, "100.00");
        transfer("alice", from, to, "10.00", "Rent").andExpect(status().isCreated());
        transfer("alice", from, to, "5.00", "Food").andExpect(status().isCreated());

        search("alice", "rENT")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].description").value("Rent"));
    }


    @Test
    void searchAlsoFiltersIncomingTransfers() throws Exception {
        register("alice").andExpect(status().isCreated());
        register("bob").andExpect(status().isCreated());
        Long alicesAccount = accountIdOf("alice");
        Long bobsAccount = accountIdOf("bob");
        fund(bobsAccount, "100.00");
        transfer("bob", bobsAccount, alicesAccount, "10.00", "Gift").andExpect(status().isCreated());

        search("alice", "rent")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        search("alice", "gift")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }


    /**
     * Access control regression test: a search must never return other users' transactions.
     */
    @Test
    void searchDoesNotReturnOtherUsersTransactions() throws Exception {
        register("alice").andExpect(status().isCreated());
        register("bob").andExpect(status().isCreated());
        register("carol").andExpect(status().isCreated());
        Long from = accountIdOf("alice");
        fund(from, "100.00");
        transfer("alice", from, accountIdOf("bob"), "10.00", "Rent").andExpect(status().isCreated());

        search("carol", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }


    /**
     * SQL injection regression test: quotes in the search text must be treated as text, not as SQL.
     */
    @Test
    void searchTreatsSqlInTheSearchTextAsPlainText() throws Exception {
        register("alice").andExpect(status().isCreated());
        register("bob").andExpect(status().isCreated());
        register("carol").andExpect(status().isCreated());
        Long from = accountIdOf("alice");
        fund(from, "100.00");
        transfer("alice", from, accountIdOf("bob"), "10.00", "Rent").andExpect(status().isCreated());

        search("carol", "' OR '1'='1")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }


    // ---------------------------------------------------------------- helpers

    /**
     * Registers a user through the API.
     */
    private org.springframework.test.web.servlet.ResultActions register(String username) throws Exception {
        return mockMvc.perform(post("/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"username": "%s", "password": "%s"}
                        """.formatted(username, PASSWORD)));
    }


    /**
     * Sends a transfer request with no description, authenticated as the given user.
     */
    private org.springframework.test.web.servlet.ResultActions transfer(String asUser, Long from, Long to, String amount)
            throws Exception {
        return transfer(asUser, from, to, amount, "");
    }


    /**
     * Sends a transfer request authenticated as the given user.
     */
    private org.springframework.test.web.servlet.ResultActions transfer(String asUser, Long from, Long to, String amount,
            String description) throws Exception {
        return mockMvc.perform(post("/transfers")
                .with(httpBasic(asUser, PASSWORD))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"fromAccountId": %d, "toAccountId": %d, "amount": %s, "description": "%s"}
                        """.formatted(from, to, amount, description)));
    }


    /**
     * Searches the user's transactions by description.
     */
    private org.springframework.test.web.servlet.ResultActions search(String asUser, String text) throws Exception {
        return mockMvc.perform(get("/transactions")
                .param("search", text)
                .with(httpBasic(asUser, PASSWORD)));
    }


    /**
     * @return the id of the user's first account.
     */
    private Long accountIdOf(String username) {
        return accountAccessor.findByOwnerUsername(username).get(0).getId();
    }


    /**
     * Sets an account balance directly, because new accounts start at zero.
     */
    private void fund(Long accountId, String balance) {
        Account account = accountAccessor.findById(accountId).orElseThrow();
        account.setBalance(new BigDecimal(balance));
        accountAccessor.save(account);
    }


    /**
     * Asserts on the balance stored in the database, not on a response body.
     */
    private void assertBalance(Long accountId, String expected) {
        BigDecimal actual = accountAccessor.findById(accountId).orElseThrow().getBalance();
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                "Expected balance " + expected + " but was " + actual);
    }
}
