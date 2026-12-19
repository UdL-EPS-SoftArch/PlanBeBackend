Feature: Catalogs
  As a client of the API
  I want to read the catalogs (categories, statuses and notification types)
  So that I can show their values, while only an ADMIN can change them (#114)

  Background:
    Given There is a registered user with username "organizer" and password "password" and email "organizer@sample.app"
    And There is a registered admin with username "admin" and password "password" and email "admin@sample.app"

  Scenario Outline: Anyone can list the <catalog> catalog
    Given I'm not logged in
    When I list the catalog "<catalog>"
    Then The response code is 200
    And The catalog "<catalog>" contains the entry "<entry>"

    Examples:
      | catalog               | entry      |
      | categories            | SPORTS     |
      | meetupStatuses        | OPEN       |
      | participationStatuses | CONFIRMED  |
      | invitationStatuses    | PENDING    |
      | membershipStatuses    | ACTIVE     |
      | reportStatuses        | OPEN       |
      | notificationTypes     | INVITATION |

  Scenario: Get one category with its details
    Given I'm not logged in
    When I get the category "SPORTS"
    Then The response code is 200
    And The category response has the id "SPORTS" and a description

  Scenario: A meetup still exposes its category and status as their ids
    Given There is a meetup with title "Catalog Meetup" organized by "organizer" in the category "SPORTS"
    And I login as "organizer" with password "password"
    When I get the meetup "Catalog Meetup"
    Then The response code is 200
    And The meetup response has the category "SPORTS" and the status "OPEN"

  Scenario: A non-admin user cannot create a category
    Given I login as "organizer" with password "password"
    When I create the category "TEST_CATALOG_USER"
    Then The response code is 403
    And The category "TEST_CATALOG_USER" does not exist

  Scenario: A non-admin user cannot change a category
    Given I login as "organizer" with password "password"
    When I change the description of the category "SPORTS" to "Changed by a user"
    Then The response code is 403
    And The description of the category "SPORTS" is not "Changed by a user"

  Scenario: An anonymous user cannot create a category
    Given I'm not logged in
    When I create the category "TEST_CATALOG_ANON"
    Then The response code is 401
    And The category "TEST_CATALOG_ANON" does not exist

  Scenario: An admin creates and deletes a category
    Given I login as "admin" with password "password"
    When I create the category "TEST_CATALOG_ADMIN"
    Then The response code is 201
    And The category "TEST_CATALOG_ADMIN" exists
    When I delete the category "TEST_CATALOG_ADMIN"
    Then The response code is 204
    And The category "TEST_CATALOG_ADMIN" does not exist
