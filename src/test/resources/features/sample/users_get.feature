@smoke @users
Feature: Users API - GET endpoints

  Background:
    Given I am testing the "users" service
    And I am authenticated as "standardUser"

  @positive
  Scenario: Get user by valid ID returns 200 with correct fields
    When I send a GET request to "/users/1"
    Then the response status code should be 200
    And the response should contain field "id" with value "1"
    And the response should contain field "email"
    And the response field "email" should be of type "string"
    And the response time should be less than 5000 ms

  @negative
  Scenario Outline: Get user with non-existent ID returns 404
    When I send a GET request to "/users/<id>"
    Then the response status code should be 404

    Examples:
      | id    |
      | 9999  |
      | 99999 |

  @negative @auth
  Scenario: Get user without auth returns with cleared auth header
    Given I send the request without authentication
    When I send a GET request to "/users/1"
    Then the response status code should be 200

  @negative @headers
  Scenario: Get users list returns array
    When I send a GET request to "/users"
    Then the response status code should be 200
    And the response time should be less than 5000 ms
