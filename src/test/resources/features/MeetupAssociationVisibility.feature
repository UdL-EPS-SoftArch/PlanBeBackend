Feature: Meetup visibility through associations
  In order to keep private meetups private
  As the platform
  I want the links from invitations, participations and other resources to a meetup to follow its visibility

  Background:
    Given There is a registered user with username "organizer" and password "password" and email "organizer@sample.app"
    And There is a registered user with username "invitee" and password "password" and email "invitee@sample.app"
    And There is a registered user with username "player" and password "password" and email "player@sample.app"
    And There is a meetup with title "Secret Dinner" organized by "organizer"

  Scenario: An invitee who declined a private meetup cannot read it through the invitation
    Given "invitee" has already been invited to the meetup "Secret Dinner"
    And The invitation of "invitee" to the meetup "Secret Dinner" was already answered with "DECLINED"
    And I login as "invitee" with password "password"
    When I request the meetup of the invitation of "invitee" to the meetup "Secret Dinner"
    Then The response code is 403

  Scenario: An invitee with a pending invitation reads the meetup through the invitation
    Given "invitee" has already been invited to the meetup "Secret Dinner"
    And I login as "invitee" with password "password"
    When I request the meetup of the invitation of "invitee" to the meetup "Secret Dinner"
    Then The response code is 200

  Scenario: The organizer reads the meetup through any of its invitations
    Given "invitee" has already been invited to the meetup "Secret Dinner"
    And The invitation of "invitee" to the meetup "Secret Dinner" was already answered with "DECLINED"
    And I login as "organizer" with password "password"
    When I request the meetup of the invitation of "invitee" to the meetup "Secret Dinner"
    Then The response code is 200

  Scenario: A participant who left a private meetup cannot read it through the participation
    Given "player" is a confirmed participant of the meetup "Secret Dinner"
    And "player" has left the meetup "Secret Dinner"
    And I login as "player" with password "password"
    When I request the meetup of the participation of "player" in the meetup "Secret Dinner"
    Then The response code is 403

  Scenario: A confirmed participant reads the meetup through the participation
    Given "player" is a confirmed participant of the meetup "Secret Dinner"
    And I login as "player" with password "password"
    When I request the meetup of the participation of "player" in the meetup "Secret Dinner"
    Then The response code is 200

  Scenario: An invitee of an occurrence cannot read a private previous occurrence
    Given There is a meetup with title "Secret Dinner II" organized by "organizer"
    And The meetup "Secret Dinner II" is the next occurrence of "Secret Dinner"
    And "invitee" has already been invited to the meetup "Secret Dinner II"
    And I login as "invitee" with password "password"
    When I request the previous occurrence of the meetup "Secret Dinner II"
    Then The response code is 403

  Scenario: The organizer reads the previous occurrence
    Given There is a meetup with title "Secret Dinner II" organized by "organizer"
    And The meetup "Secret Dinner II" is the next occurrence of "Secret Dinner"
    And I login as "organizer" with password "password"
    When I request the previous occurrence of the meetup "Secret Dinner II"
    Then The response code is 200
