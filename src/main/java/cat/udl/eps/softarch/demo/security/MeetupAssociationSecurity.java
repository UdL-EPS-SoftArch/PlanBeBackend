package cat.udl.eps.softarch.demo.security;

import jakarta.persistence.EntityManager;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * Issue #105: Spring Data REST serves an association such as /invitations/{id}/meetup from the owner entity,
 * without calling MeetupRepository.findById, so the @PreAuthorize visibility rule of the meetup (#28, RF-5.4)
 * was skipped. This check resolves the meetup the association points to and applies MeetupSecurity.canRead.
 */
@Component
public class MeetupAssociationSecurity {

    /** The associations to a Meetup, by repository path and property name, and the query that resolves them. */
    static final Map<String, String> MEETUP_ASSOCIATIONS = Map.of(
        "invitations/meetup", "select x.meetup.id from Invitation x where x.id = :id",
        "participations/meetup", "select x.meetup.id from Participation x where x.id = :id",
        "comments/meetup", "select x.meetup.id from Comment x where x.id = :id",
        "reviews/meetup", "select x.meetup.id from Review x where x.id = :id",
        "chatMessages/meetup", "select x.meetup.id from ChatMessage x where x.id = :id",
        "meetups/previousOccurrence", "select x.previousOccurrence.id from Meetup x where x.id = :id");

    private final EntityManager entityManager;
    private final MeetupSecurity meetupSecurity;

    public MeetupAssociationSecurity(EntityManager entityManager, MeetupSecurity meetupSecurity) {
        this.entityManager = entityManager;
        this.meetupSecurity = meetupSecurity;
    }

    /**
     * True when the meetup the requested association points to is visible to the current user. Requests that
     * do not resolve to a meetup (unknown id, empty association) are allowed: Spring Data REST answers them.
     */
    public boolean canRead(HttpServletRequest request) {
        // e.g. /invitations/7/meetup -> ["", "invitations", "7", "meetup"]
        String[] segments = request.getRequestURI().substring(request.getContextPath().length()).split("/");
        if (segments.length < 4) return true;
        String query = MEETUP_ASSOCIATIONS.get(segments[1] + "/" + segments[3]);
        if (query == null) return true;

        long ownerId;
        try {
            ownerId = Long.parseLong(segments[2]);
        } catch (NumberFormatException e) {
            return true;
        }
        List<Long> meetupIds = entityManager.createQuery(query, Long.class)
            .setParameter("id", ownerId)
            .getResultList();
        if (meetupIds.isEmpty() || meetupIds.get(0) == null) return true;

        try {
            return meetupSecurity.canRead(meetupIds.get(0));
        } catch (ResponseStatusException e) {
            // A GROUP meetup the user cannot see: deny like any other hidden meetup
            return false;
        }
    }
}
