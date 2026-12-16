package cat.udl.eps.softarch.demo.steps;

import cat.udl.eps.softarch.demo.domain.Meetup;
import cat.udl.eps.softarch.demo.domain.enums.Category;
import cat.udl.eps.softarch.demo.domain.enums.MeetupStatus;
import cat.udl.eps.softarch.demo.domain.enums.Visibility;
import cat.udl.eps.softarch.demo.repository.CategoryRepository;
import cat.udl.eps.softarch.demo.repository.MeetupRepository;
import cat.udl.eps.softarch.demo.repository.UserRepository;
import io.cucumber.java.After;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

/** Catalogs.feature: the catalog endpoints answer and only an ADMIN changes them (#114). */
public class CatalogStepDefs {

    @Autowired
    private StepDefs stepDefs;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private MeetupRepository meetupRepository;

    @Autowired
    private UserRepository userRepository;

    /** Categories this scenario tried to create: removed afterwards so they never leak into other scenarios. */
    private final Set<String> createdCategories = new HashSet<>();

    @After
    public void removeCreatedCategories() {
        createdCategories.stream()
            .filter(categoryRepository::existsById)
            .forEach(categoryRepository::deleteById);
        createdCategories.clear();
    }

    @When("I list the catalog {string}")
    public void iListTheCatalog(String catalog) throws Throwable {
        perform("/" + catalog);
    }

    @Then("The catalog {string} contains the entry {string}")
    public void theCatalogContainsTheEntry(String catalog, String entry) throws Throwable {
        stepDefs.result.andExpect(jsonPath("$._embedded." + catalog + "[*].id", hasItem(entry)));
    }

    @When("I get the category {string}")
    public void iGetTheCategory(String id) throws Throwable {
        perform("/categories/" + id);
    }

    @Then("The category response has the id {string} and a description")
    public void theCategoryResponseHasTheIdAndADescription(String id) throws Throwable {
        stepDefs.result
            .andExpect(jsonPath("$.id", is(id)))
            .andExpect(jsonPath("$.description", notNullValue()));
    }

    @Given("There is a meetup with title {string} organized by {string} in the category {string}")
    public void thereIsAMeetupInTheCategory(String title, String organizer, String category) {
        Meetup meetup = new Meetup();
        meetup.setTitle(title);
        meetup.setCapacity(10);
        meetup.setStartDate(Instant.now().plus(Duration.ofDays(1)));
        meetup.setEndDate(Instant.now().plus(Duration.ofDays(2)));
        meetup.setVisibility(Visibility.PUBLIC);
        meetup.setStatus(MeetupStatus.OPEN);
        meetup.setCategory(Category.valueOf(category));
        meetup.setOrganizer(userRepository.findById(organizer).orElseThrow());
        RunAs.admin(() -> meetupRepository.save(meetup));
    }

    @When("I get the meetup {string}")
    public void iGetTheMeetup(String title) throws Throwable {
        Meetup meetup = RunAs.admin(() -> meetupRepository.findByTitle(title).orElseThrow());
        perform("/meetups/" + meetup.getId());
    }

    @Then("The meetup response has the category {string} and the status {string}")
    public void theMeetupResponseHasTheCategoryAndTheStatus(String category, String status) throws Throwable {
        stepDefs.result
            .andExpect(jsonPath("$.category", is(category)))
            .andExpect(jsonPath("$.status", is(status)));
    }

    @When("I create the category {string}")
    public void iCreateTheCategory(String id) throws Throwable {
        createdCategories.add(id);
        stepDefs.result = stepDefs.mockMvc.perform(
                post("/categories")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"id\":\"" + id + "\",\"description\":\"Created by a test\",\"color\":\"#000000\"}")
                    .accept(MediaType.APPLICATION_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }

    @When("I change the description of the category {string} to {string}")
    public void iChangeTheDescriptionOfTheCategory(String id, String description) throws Throwable {
        stepDefs.result = stepDefs.mockMvc.perform(
                patch("/categories/" + id)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"description\":\"" + description + "\"}")
                    .accept(MediaType.APPLICATION_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }

    @When("I delete the category {string}")
    public void iDeleteTheCategory(String id) throws Throwable {
        stepDefs.result = stepDefs.mockMvc.perform(
                delete("/categories/" + id)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }

    @And("The category {string} exists")
    public void theCategoryExists(String id) {
        assertThat(categoryRepository.existsById(id), is(true));
    }

    @And("The category {string} does not exist")
    public void theCategoryDoesNotExist(String id) {
        assertThat(categoryRepository.existsById(id), is(false));
    }

    @And("The description of the category {string} is not {string}")
    public void theDescriptionOfTheCategoryIsNot(String id, String description) {
        assertThat(categoryRepository.findById(id).orElseThrow().getDescription(), not(is(description)));
    }

    private void perform(String path) throws Throwable {
        stepDefs.result = stepDefs.mockMvc.perform(
                get(path)
                    .accept(MediaType.APPLICATION_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }
}
