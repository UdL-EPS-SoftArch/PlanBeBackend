package cat.udl.eps.softarch.demo.steps;

import cat.udl.eps.softarch.demo.config.DBInitialization;
import cat.udl.eps.softarch.demo.domain.Interest;
import cat.udl.eps.softarch.demo.domain.enums.Category;
import cat.udl.eps.softarch.demo.repository.InterestRepository;
import cat.udl.eps.softarch.demo.repository.UserRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.in;
import static org.hamcrest.Matchers.is;

/** Default data created by DBInitialization: interests catalogue and development ADMIN (#106). */
public class DefaultDataStepDefs {
    private final DBInitialization dbInitialization;
    private final InterestRepository interestRepository;
    private final UserRepository userRepository;
    private long interestsBefore;

    public DefaultDataStepDefs(DBInitialization dbInitialization, InterestRepository interestRepository,
        UserRepository userRepository) {
        this.dbInitialization = dbInitialization;
        this.interestRepository = interestRepository;
        this.userRepository = userRepository;
    }

    @Then("Every category has at least one default interest")
    public void everyCategoryHasAtLeastOneDefaultInterest() {
        Set<String> categories = StreamSupport.stream(interestRepository.findAll().spliterator(), false)
            .map(Interest::getCategory)
            .filter(Objects::nonNull)
            .map(Category::name)
            .collect(Collectors.toSet());
        assertThat(Category.values().stream().map(Category::name).toList(), everyItem(is(in(categories))));
    }

    @When("The application initializes the database again")
    public void theApplicationInitializesTheDatabaseAgain() {
        interestsBefore = interestRepository.count();
        dbInitialization.initializeDatabase();
    }

    @Then("There is exactly {int} interest named {string}")
    public void thereIsExactlyInterestNamed(int count, String name) {
        long found = StreamSupport.stream(interestRepository.findAll().spliterator(), false)
            .filter(interest -> name.equals(interest.getName()))
            .count();
        assertThat(found, is((long) count));
    }

    @Then("The number of interests has not changed")
    public void theNumberOfInterestsHasNotChanged() {
        assertThat(interestRepository.count(), is(interestsBefore));
    }

    @Given("User {string} is an admin")
    public void userIsAnAdmin(String username) {
        assertThat(userRepository.findById(username).orElseThrow().isAdmin(), is(true));
    }
}
