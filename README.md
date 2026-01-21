# Problem Statement

During their trip to Bangkok, a group of friends collectively incurred various expenses, including flight tickets, taxi fares, museum entry fees, and meals. Each expense was covered spontaneously by different individuals within the group.

They now require an application that can calculate each individual's balance of owed money and payments within the group, detailing how much each person needs to reimburse and how much others owe them. Also, there is a need to simplify debts within groups so that they have the **least number of transactions** taking place between different group members. For Example 

A -> paid -> B   -  $40
B -> paid -> C   -  $40
C -> paid -> A   -  $10

Rather than each individual paying their debt back, we can simplify things and have only one transaction from C to A ($30), which will settle everyone's balance.

You need to create a Web Application with the necessary Rest Endpoints. 

# What do we expect?

- An application backend that fulfills the requirements mentioned above using rest API. No UI is needed.
- The submission must be pushed to this repository under the `main` branch.
- Instructions on how to run the application.
- If we move forward to the following interview, we'll ask for a short (up to 5 minutes) live demo of the application showcasing its features.
- Intergration/Unit Test are must.
- Containerization is important, think about easy way to deploy your application :) .


# What do we like in a Solution?

- Good software design, following necessary design practices.
- Proper documentation for APIs and the overall application. The reviewers should clearly understand the code structure, how to run the service and how to use the API.
- Functionality should be modularized and distributed across multiple classes, methods, or files to avoid creating a single overly complex class, method, or file, commonly referred to as a "God class".
- Code should be easily extensible & maintainable.
   
---

# Solution

## Overview
This is a Spring Boot application designed to solve the expense sharing and debt simplification problem. It provides a RESTful API to manage users, groups, and expenses, and automatically calculates the most efficient settlement plan.

## Features

- **User Management**: Create users who can participate in expense sharing.
- **Group Management**: Create groups and add members to them.
- **Expense Tracking**: Add expenses with flexible split strategies:
    - **Exact**: Specify exact amounts for each person.
    - **Equal**: Split the amount equally among selected members.
    - **Percentage**: (Extensible, not implemented) Split by percentage.
- **Debt Simplification**: Automatically calculates the net balance for each user in a group and determines the minimum number of transactions required to settle up.
- **Extensible Design**: Used Strategy pattern for split logic and standard DTO/Entity separation.

## Tech Stack

- **Java 17**
- **Spring Boot 3.5.9**
- **PostgreSQL** (Database)
- **Docker & Docker Compose** (Containerization)
- **Gradle** (Build Tool)
- **Lombok** (Boilerplate reduction)

---

## How to Run

### Prerequisites
- Docker & Docker Compose
- Java 17 (optional, if running locally without Docker)

### Option 1: Using Docker

This will build the application image and run it. The application connects to a configured external PostgreSQL database.

1.  **Build and Run**:
    execute command -> docker-compose up --build

2.  **Access**:
    The application will start on port `8080`.
    Base URL: `http://localhost:8080`

### Option 2: Running Locally with Gradle

1.  **Build**:

    first build the project using command -> ./gradlew clean build


2.  **Run**:

    then run -> ./gradlew bootRun


---

## API Documentation

### 1. User Management

**Create User**
- **URL**: `POST /v1/api/users/create`
- **Body**:
  ```json
  {
    "name": "A",
    "email": "a@example.com"
  }
  ```
- **Response**:
  ```json
  {
    "success": true,
    "message": "User created successfully",
    "data": { "id": 1, "name": "A", "email": "a@example.com" }
  }
  ```

### 2. Group Management

**Create Group**
- **URL**: `POST /v1/api/groups/create`
- **Body**:
  ```json
  { "name": "Bangkok Trip" }
  ```

**Add Member to Group**
- **URL**: `POST /v1/api/groups/{groupId}/members/{userId}`

### 3. Expenses

**Add Expense (Exact Split)**
- **URL**: `POST /v1/api/expenses`
- **Body**:
  ```json
  {
    "description": "Dinner",
    "amount": 100.00,
    "payerId": 1,
    "groupId": 1,
    "splitType": "EXACT",
    "splits": [
        { "userId": 1, "amount": 50.00 },
        { "userId": 2, "amount": 50.00 }
    ]
  }
  ```

**Add Expense (Equal Split - Auto Calculated)**
- **URL**: `POST /v1/api/expenses`
- **Body**:
  ```json
  {
    "description": "Taxi",
    "amount": 30.00,
    "payerId": 1,
    "groupId": 1,
    "splitType": "EQUAL",
    "splits": [
        { "userId": 1 },
        { "userId": 2 },
        { "userId": 3 }
    ]
  }
  ```

### 4. Settlements

**Get Settlement Plan**
- **URL**: `GET /v1/api/groups/{groupId}/settlements`
- **Response**: Returns a list of transactions needed to settle debts.
  ```json
  {
    "success": true,
    "message": "Settlements calculated successfully",
    "data": [
        {
            "fromUserId": 3,
            "fromUserName": "Charlie",
            "toUserId": 1,
            "toUserName": "Alice",
            "amount": 30.00
        }
    ]
  }
  ```

---

## Architecture & Design

- **Controller Layer**: Handles HTTP requests and returns standardized `ApiResponse`.
- **Service Layer**: Contains business logic.
    - `ExpenseService`: Manages expense creation and updates balances atomically.
    - `SettlementService`: Calculates the simplified debt graph.
- **Strategy Pattern**: `ExpenseSplitStrategy` interface allows easy addition of new split types (e.g., Percentage, Shares) without modifying the core service.
- **Data Integrity**: Used atomic SQL updates for user balances instead of pessimistic locking to prevent deadlock scenarios and serve a high throughput.


classDiagram
    class UserController {
        +createUser(User) ResponseEntity~ApiResponse~
    }
    class GroupController {
        +createGroup(Group) ResponseEntity~ApiResponse~
        +addMember(Long, Long) ResponseEntity~ApiResponse~
    }
    class ExpenseController {
        +addExpense(AddExpenseRequest) ResponseEntity~ApiResponse~
        +getSettlements(Long) ResponseEntity~ApiResponse~
    }

    class ExpenseService {
        +addExpense(AddExpenseRequest) Expense
    }
    class GroupService {
        +createGroup(Group) Group
        +addMember(Long, Long) void
    }
    class SettlementService {
        +calculateSettlements(Long) List~SettlementTransaction~
    }

    class ExpenseSplitStrategy {
        <<interface>>
        +getSplitType() SplitType
        +calculateSplits(BigDecimal, List~SplitRequest~) Map~Long, BigDecimal~
    }
    class ExactSplitStrategy {
        +calculateSplits(...)
    }
    class EqualSplitStrategy {
        +calculateSplits(...)
    }
    class PercentageSplitStrategy {
        +calculateSplits(...)
    }
    class ExpenseSplitStrategyFactory {
        +getStrategy(SplitType) ExpenseSplitStrategy
    }

    class User {
        -Long id
        -String name
    }
    class Group {
        -Long id
        -String name
    }
    class UserGroupBalance {
        -Long id
        -BigDecimal balance
    }
    class Expense {
        -Long id
        -BigDecimal amount
        -ExpenseType type
    }
    class ExpenseSplit {
        -Long id
        -BigDecimal amount
    }

    UserController ..> User : uses
    GroupController --> GroupService
    ExpenseController --> ExpenseService
    ExpenseController --> SettlementService

    ExpenseService --> ExpenseSplitStrategyFactory
    ExpenseSplitStrategyFactory ..> ExpenseSplitStrategy
    ExpenseSplitStrategy <|.. ExactSplitStrategy
    ExpenseSplitStrategy <|.. EqualSplitStrategy
    ExpenseSplitStrategy <|.. PercentageSplitStrategy

    Group "1" --> "*" User : members
    UserGroupBalance "*" --> "1" User
    UserGroupBalance "*" --> "1" Group
    
    Expense "1" --> "1" User : payer
    Expense "1" --> "1" Group : group
    Expense "1" *-- "*" ExpenseSplit : splits
    ExpenseSplit "*" --> "1" User : user