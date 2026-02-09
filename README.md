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

## Application is deployed on GCP
 for testing purpose you can use -> https://expensesharing-805826926574.asia-south1.run.app
 
![UML Diagram](docs/uml_diagram.png)


