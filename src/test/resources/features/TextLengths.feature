Feature: Text lengths
  As a user
  I want to save texts up to their documented limit
  So that a long description is not rejected as a "conflict" by the database (#115)

  Background:
    Given There is a registered user with username "organizer" and password "password" and email "organizer@sample.app"
    And There is a registered user with username "alice" and password "password" and email "alice@sample.app"

  Scenario: Create a group with a 500-character description
    Given I login as "organizer" with password "password"
    When I create a group whose description has 500 characters
    Then The response code is 201

  Scenario: A group description longer than 500 characters is a validation error
    Given I login as "organizer" with password "password"
    When I create a group whose description has 501 characters
    Then The response code is 400

  Scenario: Create a group with a 512-character avatar URL
    Given I login as "organizer" with password "password"
    When I create a group whose avatar URL has 512 characters
    Then The response code is 201

  Scenario: A group name longer than 255 characters is a validation error
    Given I login as "organizer" with password "password"
    When I create a group whose name has 256 characters
    Then The response code is 400

  Scenario: Create a meetup with a 2000-character description
    Given I login as "organizer" with password "password"
    When I create a meetup whose description has 2000 characters
    Then The response code is 201

  Scenario: A meetup description longer than 2000 characters is a validation error
    Given I login as "organizer" with password "password"
    When I create a meetup whose description has 2001 characters
    Then The response code is 400

  Scenario: Update the bio with 500 characters
    Given I login as "alice" with password "password"
    When I update the bio of "alice" with a text of 500 characters
    Then The response code is 200

  Scenario: Comment with 500 characters
    Given a meetup "Long Texts" exists created by "organizer" with visibility "PUBLIC"
    And I login as "alice" with password "password"
    When I comment a text of 500 characters on the meetup "Long Texts"
    Then The response code is 201

  Scenario: Send a chat message with 500 characters
    Given a meetup "Long Texts" exists created by "organizer" with visibility "PUBLIC"
    And "alice" is a confirmed participant of the meetup "Long Texts"
    And I login as "alice" with password "password"
    When I send a chat message of 500 characters to the meetup "Long Texts"
    Then The response code is 201

  Scenario: Review with 500 characters
    Given There is a "FINISHED" meetup "Finished Long Texts" with a confirmed participant "alice"
    And I login as "alice" with password "password"
    When I review the meetup "Finished Long Texts" with rating 5 and a text of 500 characters
    Then The response code is 201
