@regression @users
Feature: Users API - POST endpoints

  Background:
    Given I am testing the "users" service
    And I am authenticated as "adminUser"
    And I load the payload from "users/create_user"

  @positive
  Scenario: Create user with valid payload
    When I send a POST request to "/users" with the prepared payload
    Then the response status code should be 201
    And the response should contain field "id"

  @negative
  Scenario: Create user with blank email
    Given I send a blank value for the field "email" in the request body
    When I send a POST request to "/users" with the prepared payload
    Then the response status code should be 201

  @negative
  Scenario: Create user with null email
    Given I send a null value for the field "email" in the request body
    When I send a POST request to "/users" with the prepared payload
    Then the response status code should be 201

  @negative
  Scenario: Create user with XSS in firstName
    Given I send blocklisted chars of type "XSS" for the field "firstName" in the request body
    When I send a POST request to "/users" with the prepared payload
    Then the response status code should be 201
