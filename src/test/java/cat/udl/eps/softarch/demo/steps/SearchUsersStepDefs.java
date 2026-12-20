package cat.udl.eps.softarch.demo.steps;

import cat.udl.eps.softarch.demo.domain.User;
import cat.udl.eps.softarch.demo.repository.UserRepository;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

public class SearchUsersStepDefs {
    private final StepDefs stepDefs;
    private final UserRepository userRepository;

    public SearchUsersStepDefs(StepDefs stepDefs, UserRepository userRepository) {
        this.stepDefs = stepDefs;
        this.userRepository = userRepository;
    }

    @Given("User {string} has the display name {string}")
    public void userHasTheDisplayName(String username, String displayName) {
        User user = userRepository.findById(username).orElseThrow();
        user.setDisplayName(displayName);
        userRepository.save(user);
    }

    @When("I search users by {string}")
    public void iSearchUsersBy(String text) throws Throwable {
        perform(search(text));
    }

    @When("I search users by {string} with page size {int}")
    public void iSearchUsersByWithPageSize(String text, int size) throws Throwable {
        perform(search(text).param("size", String.valueOf(size)));
    }

    /** Checks the exact list, in order. */
    @Then("The users found are {string}")
    public void theUsersFoundAre(String usernames) throws Throwable {
        stepDefs.result.andExpect(jsonPath("$._embedded.users[*].username", contains(usernames.split(", "))));
    }

    @And("No users are found")
    public void noUsersAreFound() throws Throwable {
        stepDefs.result.andExpect(jsonPath("$._embedded.users", hasSize(0)));
    }

    @And("The search matches {int} users in total")
    public void theSearchMatchesUsersInTotal(int total) throws Throwable {
        stepDefs.result.andExpect(jsonPath("$.page.totalElements", is(total)));
    }

    @And("The users found do not show their personal data")
    public void theUsersFoundDoNotShowTheirPersonalData() throws Throwable {
        stepDefs.result
            .andExpect(jsonPath("$._embedded.users[*].birthDate").doesNotExist())
            .andExpect(jsonPath("$._embedded.users[*].age").doesNotExist())
            .andExpect(jsonPath("$._embedded.users[*].gender").doesNotExist())
            .andExpect(jsonPath("$._embedded.users[*].password").doesNotExist());
    }

    private static MockHttpServletRequestBuilder search(String text) {
        return get("/users/search/findByText").param("text", text);
    }

    private void perform(MockHttpServletRequestBuilder request) throws Throwable {
        stepDefs.result = stepDefs.mockMvc.perform(
                request.accept(MediaType.APPLICATION_JSON).with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }
}
