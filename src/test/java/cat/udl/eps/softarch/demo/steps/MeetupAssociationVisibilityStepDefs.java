package cat.udl.eps.softarch.demo.steps;

import cat.udl.eps.softarch.demo.domain.Invitation;
import cat.udl.eps.softarch.demo.domain.Meetup;
import cat.udl.eps.softarch.demo.domain.Participation;
import cat.udl.eps.softarch.demo.domain.enums.ParticipationStatus;
import cat.udl.eps.softarch.demo.repository.InvitationRepository;
import cat.udl.eps.softarch.demo.repository.MeetupRepository;
import cat.udl.eps.softarch.demo.repository.ParticipationRepository;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;

public class MeetupAssociationVisibilityStepDefs {
    private final StepDefs stepDefs;
    private final MeetupRepository meetupRepository;
    private final InvitationRepository invitationRepository;
    private final ParticipationRepository participationRepository;

    public MeetupAssociationVisibilityStepDefs(StepDefs stepDefs, MeetupRepository meetupRepository,
        InvitationRepository invitationRepository, ParticipationRepository participationRepository) {
        this.stepDefs = stepDefs;
        this.meetupRepository = meetupRepository;
        this.invitationRepository = invitationRepository;
        this.participationRepository = participationRepository;
    }

    @Given("{string} has left the meetup {string}")
    public void hasLeftTheMeetup(String username, String title) {
        Participation participation = participationRepository
            .findLatestByParticipantIdAndMeetupId(username, meetup(title).getId()).orElseThrow();
        participation.setStatus(ParticipationStatus.CANCELLED);
        participationRepository.save(participation);
    }

    @Given("The meetup {string} is the next occurrence of {string}")
    public void theMeetupIsTheNextOccurrenceOf(String title, String previousTitle) {
        Meetup meetup = meetup(title);
        meetup.setPreviousOccurrence(meetup(previousTitle));
        RunAs.admin(() -> meetupRepository.save(meetup));
    }

    @When("I request the meetup of the invitation of {string} to the meetup {string}")
    public void iRequestTheMeetupOfTheInvitation(String username, String title) throws Throwable {
        Invitation invitation = invitationRepository
            .findByInviteeIdAndMeetupId(username, meetup(title).getId()).orElseThrow();
        perform(invitation.getUri() + "/meetup");
    }

    @When("I request the meetup of the participation of {string} in the meetup {string}")
    public void iRequestTheMeetupOfTheParticipation(String username, String title) throws Throwable {
        Participation participation = participationRepository
            .findLatestByParticipantIdAndMeetupId(username, meetup(title).getId()).orElseThrow();
        perform(participation.getUri() + "/meetup");
    }

    @When("I request the previous occurrence of the meetup {string}")
    public void iRequestThePreviousOccurrenceOfTheMeetup(String title) throws Throwable {
        perform(meetup(title).getUri() + "/previousOccurrence");
    }

    private Meetup meetup(String title) {
        return meetupRepository.findByTitle(title).orElseThrow();
    }

    private void perform(String path) throws Throwable {
        stepDefs.result = stepDefs.mockMvc.perform(
                get(path)
                    .accept(MediaType.APPLICATION_JSON)
                    .with(AuthenticationStepDefs.authenticate()))
            .andDo(print());
    }
}
