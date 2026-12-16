package cat.udl.eps.softarch.demo.steps;

import io.cucumber.java.en.When;
import org.springframework.http.MediaType;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

/**
 * TextLengths.feature (#115): texts up to the validation limit are stored, longer ones get a 400 instead of
 * failing in the database (which Spring Data REST reported as a misleading 409).
 */
public class TextLengthStepDefs {

    private final StepDefs stepDefs;
    private final CommentMeetupStepDefs commentSteps;
    private final MeetupChatStepDefs chatSteps;
    private final ReviewMeetupStepDefs reviewSteps;
    private final ProfileStepDefs profileSteps;

    public TextLengthStepDefs(StepDefs stepDefs, CommentMeetupStepDefs commentSteps, MeetupChatStepDefs chatSteps,
                              ReviewMeetupStepDefs reviewSteps, ProfileStepDefs profileSteps) {
        this.stepDefs = stepDefs;
        this.commentSteps = commentSteps;
        this.chatSteps = chatSteps;
        this.reviewSteps = reviewSteps;
        this.profileSteps = profileSteps;
    }

    /** A text of exactly {@code length} characters. */
    static String textOf(int length) {
        return "a".repeat(length);
    }

    @When("I create a group whose name has {int} characters")
    public void iCreateAGroupWhoseNameHas(int length) throws Throwable {
        Map<String, Object> group = new LinkedHashMap<>();
        group.put("name", textOf(length));
        postJson("/groups", group);
    }

    @When("I create a group whose description has {int} characters")
    public void iCreateAGroupWhoseDescriptionHas(int length) throws Throwable {
        Map<String, Object> group = new LinkedHashMap<>();
        group.put("name", "Group with a long description");
        group.put("description", textOf(length));
        postJson("/groups", group);
    }

    @When("I create a group whose avatar URL has {int} characters")
    public void iCreateAGroupWhoseAvatarUrlHas(int length) throws Throwable {
        String prefix = "https://example.com/";
        Map<String, Object> group = new LinkedHashMap<>();
        group.put("name", "Group with a long avatar URL");
        group.put("avatarUrl", prefix + textOf(length - prefix.length()));
        postJson("/groups", group);
    }

    @When("I create a meetup whose description has {int} characters")
    public void iCreateAMeetupWhoseDescriptionHas(int length) throws Throwable {
        Map<String, Object> meetup = new LinkedHashMap<>();
        meetup.put("title", "Meetup with a long description");
        meetup.put("description", textOf(length));
        meetup.put("capacity", 5);
        meetup.put("category", "SPORTS");
        meetup.put("visibility", "PUBLIC");
        meetup.put("status", "OPEN");
        meetup.put("startDate", "2030-03-01T10:00:00Z");
        meetup.put("endDate", "2030-03-01T12:00:00Z");
        postJson("/meetups", meetup);
    }

    @When("I comment a text of {int} characters on the meetup {string}")
    public void iCommentATextOfCharacters(int length, String title) throws Throwable {
        commentSteps.iCommentOnTheMeetup(textOf(length), title);
    }

    @When("I send a chat message of {int} characters to the meetup {string}")
    public void iSendAChatMessageOfCharacters(int length, String title) throws Throwable {
        chatSteps.iSendTheChatMessage(textOf(length), title);
    }

    @When("I review the meetup {string} with rating {int} and a text of {int} characters")
    public void iReviewTheMeetupWithATextOfCharacters(String title, int rating, int length) throws Throwable {
        reviewSteps.iReviewTheMeetup(title, rating, textOf(length));
    }

    @When("I update the bio of {string} with a text of {int} characters")
    public void iUpdateTheBioWithATextOfCharacters(String username, int length) throws Throwable {
        profileSteps.iUpdateTheProfileOfUserWith(username, Map.of("bio", textOf(length)));
    }

    private void postJson(String path, Map<String, Object> body) throws Throwable {
        stepDefs.result = stepDefs.mockMvc.perform(
                post(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(stepDefs.mapper.writeValueAsString(body))
                    .characterEncoding(StandardCharsets.UTF_8)
                    .accept(MediaType.APPLICATION_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }
}
