package cat.udl.eps.softarch.demo;

import cat.udl.eps.softarch.demo.domain.User;
import cat.udl.eps.softarch.demo.domain.enums.Gender;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** #113: the user's toString() ends up in the logs, so it must not hold the password or personal data. */
class UserToStringTest {

    @Test
    void toStringLeavesOutThePasswordAndPersonalData() {
        User user = new User();
        user.setId("someone");
        user.setEmail("someone@sample.app");
        user.setPassword("PlainSecret123");
        user.setBirthDate(LocalDate.of(2000, 5, 17));
        user.setGender(Gender.FEMALE);

        String text = user.toString();

        assertThat(text).contains("someone");
        assertThat(text).doesNotContain("PlainSecret123", "someone@sample.app", "2000-05-17", "FEMALE", "password=", "email=");

        user.encodePassword();
        assertThat(user.toString()).doesNotContain(user.getPassword());
    }
}
