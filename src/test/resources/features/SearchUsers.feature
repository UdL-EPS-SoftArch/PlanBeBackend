Feature: Search Users
  In order to invite people to my meetups
  As a user
  I want to find other users by their username or display name

  Background:
    Given There is a registered user with username "searcher" and password "password" and email "searcher@sample.app"
    And There is a registered user with username "mgarcia" and password "password" and email "mgarcia@sample.app"
    And There is a registered user with username "bertaz" and password "password" and email "bertaz@sample.app"
    And There is a registered user with username "zubiri3" and password "password" and email "zubiri3@sample.app"
    And User "mgarcia" has the display name "Maria Zubiri"
    And User "bertaz" has the display name "berta zubiri"

  Scenario: Search users by part of the display name, ignoring case
    Given I login as "searcher" with password "password"
    When I search users by "MARIA ZUB"
    Then The response code is 200
    And The users found are "mgarcia"

  Scenario: Search users by part of the username, ignoring case
    Given I login as "searcher" with password "password"
    When I search users by "MGAR"
    Then The response code is 200
    And The users found are "mgarcia"

  Scenario: Users are sorted by display name, or by username when they have none
    Given I login as "searcher" with password "password"
    When I search users by "zubiri"
    Then The users found are "bertaz, mgarcia, zubiri3"

  Scenario: The search returns at most one page of results
    Given I login as "searcher" with password "password"
    When I search users by "zubiri" with page size 2
    Then The users found are "bertaz, mgarcia"
    And The search matches 3 users in total

  Scenario: Wildcard characters are searched literally
    Given I login as "searcher" with password "password"
    When I search users by "%"
    Then The response code is 200
    And No users are found

  Scenario: Users blocked by the searcher are not found
    Given "searcher" has already blocked "mgarcia"
    And I login as "searcher" with password "password"
    When I search users by "zubiri"
    Then The users found are "bertaz, zubiri3"

  Scenario: A user still finds who has blocked them, so the block is not revealed
    Given "mgarcia" has already blocked "searcher"
    And I login as "searcher" with password "password"
    When I search users by "mgarcia"
    Then The users found are "mgarcia"

  Scenario: The search does not show personal data
    Given User "mgarcia" has birth date "2000-05-20" and gender "FEMALE"
    And I login as "searcher" with password "password"
    When I search users by "mgarcia"
    Then The users found are "mgarcia"
    And The users found do not show their personal data

  Scenario: Anonymous users cannot search users
    Given I'm not logged in
    When I search users by "mgarcia"
    Then The response code is 401
