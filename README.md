# BookEasy CMPT 276 Project

**Group 2:** Maria Jiang, Preethi Chidambaram, Draco Dominus, Vaibhav Grover, and (Edwin) Junyu Chen

**Project:** Hair Salon Appointment Booking and Management System

## Project Overview

BookEasy is a web-based appointment booking and management system designed for beauty salons and their customers. It provides customers with a convenient way to book and manage appointments while helping salon owners organize their schedules, manage their services, and understand their business performance.

Each salon has a dedicated public page where customers can view salon information, browse photos, sort and filter services, check prices and availability, and start a booking. Customers can select a service, date, and time before logging in to review and confirm their appointment.

Salon owners can manage their salon profiles, services, prices, service durations, opening hours, appointments, and customer feedback. They can also access an analytics dashboard that provides booking statistics, revenue trends, and data-driven recommendations.

**Live Application:** [https://cmpt276-project-icc0.onrender.com](https://cmpt276-project-icc0.onrender.com)

The application can also be run locally at [http://localhost:8080](http://localhost:8080) after completing the installation steps below.

## Iteration 1

Our main focus for Iteration 1 was building the foundational features of BookEasy, including authentication, customer and salon owner dashboards, salon management, and appointment booking.

Key work completed included:

1. **Authentication:** Customer and salon owner account creation, login, and logout functionality.
2. **Salon Owner Dashboard:** A dashboard for owners to manage their services, availability, and salon settings.
3. **Customer Dashboard:** A dashboard for customers to view and manage their appointments.
4. **Public Salon Page:** A page where customers can browse salon information and access booking options.
5. **Testing:** Controller tests for authentication, booking, appointments, and public salon pages.
6. **Styling:** CSS and Bootstrap integration to improve the appearance and consistency of the application.
7. **Notifications:** Email confirmation messages for customers after successfully booking an appointment.

## Iteration 2

Our main focus for Iteration 2 was improving the customer booking flow, expanding account and appointment management, integrating external services, and adding analytics to the salon owner dashboard.

Key work completed included:

1. **Guest Booking Flow:** Customers can select a service, date, and time as guests. Their selections are preserved when they log in to review and confirm the booking.
2. **Appointment Management:** Customers can reschedule appointments. Booking and rescheduling check for overlapping appointments, including after a salon changes its opening hours.
3. **Account Settings:** Customers and salon owners can update their name, phone number, and notification preferences, and change their password.
4. **Booking Confirmations:** Customers can choose to receive booking confirmations by email, SMS, or both.
5. **Google Calendar Integration:** Customers can connect Google Calendar to synchronize calendar events when they book, reschedule, or cancel an appointment.
6. **Salon Analytics:** Salon owners can view their total number of appointments, most popular service, busiest appointment time, and estimated revenue.

## Iteration 3

Our main focus for Iteration 3 was completing the application by improving authentication, service browsing, appointment management, salon owner functionality, customer communication, and business analytics. We also focused on improving the overall user experience, expanding automated testing, and preparing BookEasy for its final deployment.

Key work completed included:

1. **Google Authentication:** Customers can register and log in using their Google accounts, with the ability to select which Google account they want to use.
2. **Password Recovery:** Customers and salon owners can request a password reset through email if they forget their password.
3. **User Interface Consistency:** Updated the application's colour theme, layouts, and interface elements to provide a more consistent user experience.
4. **Recently Visited Salons:** Customers can access salons through their dedicated public links and revisit their three most recently visited salons from their dashboard.
5. **Service Durations and Availability:** Salon owners can configure service durations. Available appointment times are calculated based on service duration, opening hours, existing appointments, and the current time.
6. **Printable Daily Schedule:** Salon owners can view and print their complete appointment schedule for the current day.
7. **Returning Customer Indicators:** Salon owners can identify customers who have previously completed an appointment at their salon.
8. **Salon Photo Galleries:** Salon owners can upload and remove photos displayed on their public salon pages.
9. **Service Sorting and Filtering:** Customers can sort services by price or alphabetical order and filter services using preset or custom price ranges.
10. **Appointment History and Rebooking:** Customers can view upcoming and past appointments separately and conveniently rebook services from previous appointments.
11. **Appointment Change Notifications:** Customers can receive email and SMS notifications when they reschedule or cancel appointments, according to their notification preferences.
12. **Customer Feedback:** Customers can submit ratings and comments after completing appointments. Salon owners can view feedback and average ratings for their salon.
13. **Enhanced Salon Analytics:** Salon owners can filter analytics by the last 7 or 30 days, view booking and revenue trends, identify their busiest booking day, and receive Smart Salon Insights based on appointment activity.
14. **Testing and Refinement:** Expanded automated testing and manual testing scenarios, addressed validation and regression issues, and improved the reliability of existing functionality.

## Application Features

### Authentication Features

- Customer and salon owner registration.
- Login and logout functionality.
- Account access based on user roles.
- Google account registration and sign-in for customers.
- Google account selection during authentication.
- Email-based password recovery for password-based accounts.
- Customers and salon owners can update their name, phone number, and notification preferences.
- Password-based users can change their password by entering their current password and a new password.

### Customer Features

- Access salons through dedicated public salon links.
- Revisit recently viewed salons from the customer dashboard.
- View salon information, opening hours, photos, services, and prices.
- Sort salon services by price or alphabetical order.
- Filter services using preset or custom price ranges.
- Choose a service, date, and time as a guest, then log in to review and confirm the booking.
- Book or reschedule appointments based on service duration and salon availability.
- Prevent booking appointments in the past or during unavailable time slots.
- View upcoming and past appointments in separate sections.
- View appointment details, reschedule appointments, or cancel appointments.
- Rebook services from previous appointments.
- Submit ratings and comments after completing an appointment.
- Connect or disconnect Google Calendar from the customer dashboard when calendar synchronization is enabled.

### Salon Owner Features

- Manage salon information and profiles.
- Add, edit, and delete salon services.
- Configure service prices and durations.
- Set opening hours and appointment availability.
- Upload and remove photos displayed on the public salon page.
- Manage a photo gallery containing up to five images.
- View a paginated list of today's and upcoming appointments.
- View appointment counts for today, this week, and appointments after today.
- View and print the complete daily appointment schedule.
- Identify returning customers on the appointment list.
- View customer ratings, comments, and average feedback ratings.
- Access salon analytics and data-driven recommendations.

### Salon Analytics Features

- Filter salon analytics by the last 7 or 30 days.
- View the total number of appointments within the selected date range.
- Identify the most popular booked service.
- Identify the busiest appointment time.
- Identify the busiest booking day of the week.
- View estimated revenue based on recorded appointment prices.
- View daily booking and revenue trends for the 7-day period.
- View weekly booking and revenue trends for the 30-day period.
- Automatically update analytics metrics and charts when the selected date range changes.
- Display appropriate empty-state messages when appointment data is unavailable.
- Receive Smart Salon Insights that identify popular services, dominant booking days, and changes in booking performance.
- Compare booking activity against the previous equivalent period when sufficient historical data is available.

### Notification Features

- Customers can choose email, SMS, or both for appointment notifications. SMS requires a valid phone number.
- BookEasy attempts to send confirmation notifications after a successful booking.
- Customers can receive updated appointment information when rescheduling.
- Customers can receive cancellation notifications when cancelling an appointment.
- Notification delivery is attempted through the customer's selected channels when those channels are enabled.
- Notification delivery failures do not reverse successfully saved appointment changes.

### Google Calendar Features

- Customers can authorize BookEasy to access their Google Calendar.
- Confirmed appointments can be automatically added to Google Calendar.
- Rescheduled appointments update their corresponding calendar events.
- Cancelled appointments remove their corresponding calendar events.
- Customers can disconnect Google Calendar from their dashboard.
- Calendar synchronization failures do not reverse successfully saved appointment changes.

## Technologies Used

| Technology                | Purpose                                           |
| ------------------------- | ------------------------------------------------- |
| Java 17                   | Backend programming language                      |
| Spring Boot               | Application framework                             |
| Spring MVC                | Model-View-Controller architecture                |
| Spring Security           | Authentication and authorization                  |
| Spring Data JPA           | Database access and persistence                   |
| PostgreSQL                | Application database                              |
| Thymeleaf                 | Server-side HTML templates                        |
| HTML, CSS, and JavaScript | Frontend development                              |
| Bootstrap                 | Interface styling and responsive layouts          |
| Maven                     | Dependency management, build process, and testing |
| JUnit and Mockito         | Automated unit and integration testing            |
| Google OAuth 2.0          | Google account authentication                     |
| Google Calendar API       | Appointment calendar synchronization              |
| Brevo API                 | Email notifications and password recovery         |
| Twilio API                | SMS notifications                                 |
| Docker                    | Application containerization                      |
| Render                    | Application hosting and deployment                |
| Git and GitHub            | Version control and team collaboration            |

## Installation and Setup

### Prerequisites

The following software is required for local development:

- Java JDK 17
- Git
- PostgreSQL for PostgreSQL-backed local development
- A code editor, such as Visual Studio Code

The project includes the Maven Wrapper, so a separate Maven installation is not required.

### Clone the Repository

Run the following commands in your terminal:

    git clone https://github.com/preethi-ca/cmpt276-project.git
    cd cmpt276-project

### Start the Application

On macOS or Linux:

    ./mvnw spring-boot:run

On Windows PowerShell:

    .\mvnw.cmd spring-boot:run

Open the application in your browser:

[http://localhost:8080](http://localhost:8080)

Database settings and external service credentials must be configured as required by the application's selected environment.

Google authentication, Google Calendar synchronization, email notifications, SMS notifications, and email-based password recovery require the corresponding external service configuration.

Sensitive credentials and API keys should not be committed to the repository.

## Deployment

BookEasy is deployed using Render.

**Live Application:** [https://cmpt276-project-icc0.onrender.com](https://cmpt276-project-icc0.onrender.com)

The application is containerized using Docker and uses PostgreSQL for persistent data storage in the deployed environment.

The Docker build uses Java 17 and packages the application with tests skipped. The automated test suite should be executed separately using the commands provided in the Testing section.

## Testing

BookEasy uses JUnit, Mockito, Spring Boot testing tools, and MockMvc to verify application functionality. Automated testing includes unit tests, controller tests, integration tests, validation tests, and regression tests.

### Running Automated Tests

On macOS or Linux:

    ./mvnw test

On Windows PowerShell:

    .\mvnw.cmd test

Tests should be executed using the appropriate local test configuration rather than the live deployment database.

### Automated Testing Coverage

- **Authentication and Account Management:** Account registration, Google authentication, Google account selection, session persistence, password changes, password recovery, reset token validation, and role-based access restrictions.
- **Appointment Management:** Appointment booking, rescheduling, cancellation, appointment history, rebooking, ownership validation, and prevention of invalid or overlapping appointments.
- **Salon Management:** Salon profiles, recently visited salons, service durations, opening hours, photo gallery management, printable schedules, and returning customer indicators.
- **Service Filtering:** Validation of minimum and maximum prices, decimal values, invalid inputs, and price boundaries.
- **Notifications:** Email and SMS message generation, notification preferences, appointment change notifications, and external provider failure handling.
- **Google Calendar Integration:** Calendar authorization, connection management, event creation, event updates, event removal, and synchronization failure handling.
- **Customer Feedback:** Feedback submission, duplicate feedback prevention, completed appointment restrictions, and salon-specific feedback access.
- **Salon Analytics:** Date-range calculations, appointment totals, popular services, busiest booking times and days, estimated revenue, daily and weekly trends, empty states, and Smart Salon Insights.
- **Regression Testing:** Service renaming, concurrent booking requests, preservation of existing appointments, database persistence, and handling of insufficient historical booking data.

Mock external services and isolated test databases are used where appropriate to test application behaviour without relying on live third-party services.

### Manual Testing

Manual testing scenarios are documented within the acceptance criteria of each user story in the project requirements document.

These scenarios cover user workflows, interface behaviour, validation, error handling, and expected application responses.

Visual consistency and certain service sorting and filtering behaviours require manual browser-based verification because their automated coverage is limited.

A detailed breakdown of manual and automated testing for each Iteration 3 user story is provided in the final project requirements document.

## How to Book an Appointment

Customers can book an appointment through BookEasy by following these steps:

1. **Open a Salon Page:** Visit a salon's dedicated public link. For example, Sally Salon can be accessed at [https://cmpt276-project-icc0.onrender.com/salons/sally-salon](https://cmpt276-project-icc0.onrender.com/salons/sally-salon).
2. **Browse Services:** View the salon's information, photos, available services, prices, and service durations. Use sorting or filtering options if needed.
3. **Select an Appointment:** Choose a preferred service, date, and available time slot. These selections can be made as a guest.
4. **Create an Account or Log In:** Register as a customer, log in to an existing account, or sign in using Google.
5. **Review and Confirm Booking:** Review the appointment details and submit the booking request.
6. **Check Your Confirmation:** The confirmation page displays the booking result. Depending on notification preferences and enabled channels, BookEasy may also send an email, SMS, or both.
7. **Google Calendar Synchronization:** If Google Calendar is connected, BookEasy attempts to add the appointment to the customer's calendar.
8. **Manage Appointments:** Open My Appointments to view upcoming appointments, reschedule or cancel an appointment, review past appointments, or rebook a previous service.
9. **Leave Feedback:** After completing an appointment, customers can submit a rating and comment about their experience.

## How to Manage a Salon

Salon owners can manage their business through BookEasy by following these steps:

1. **Register or Log In:** Create a salon owner account or log in to an existing account.
2. **Set Up a Salon Profile:** Enter salon information, contact details, and opening hours.
3. **Manage Services:** Add services and configure their descriptions, prices, and durations.
4. **Upload Salon Photos:** Add images to the public salon page.
5. **Share the Salon Link:** Provide customers with the salon's dedicated public booking link.
6. **Manage Appointments:** View today's and upcoming appointments, identify returning customers, and print the daily schedule.
7. **Review Customer Feedback:** View customer ratings and comments for completed appointments.
8. **Monitor Salon Performance:** Open the analytics dashboard, select a date range, and review appointment statistics, booking trends, revenue trends, and Smart Salon Insights.

## System Architecture

BookEasy follows the Model-View-Controller (MVC) architecture using Spring Boot.

- **Model:** Manages application data, including customer accounts, salon information, services, appointments, and customer feedback.
- **View:** Provides the user interface through HTML, CSS, JavaScript, Bootstrap, and Thymeleaf templates.
- **Controller:** Handles incoming user requests, manages navigation, validates input, and connects the frontend with backend services.
- **Service Layer:** Implements business logic for authentication, booking management, salon management, notifications, feedback, and analytics.
- **Repository Layer:** Provides database access using Spring Data JPA.
- **Database:** PostgreSQL stores persistent application information, including accounts, salons, services, appointments, and feedback.
- **Authentication:** Spring Security manages account authentication, authorization, and role-based access. Google OAuth 2.0 supports Google account sign-in.
- **Booking Notifications:** Brevo provides email notifications and Twilio provides SMS notifications.
- **Google Calendar:** Customers can authorize BookEasy to create, update, and remove calendar events corresponding to their appointments.
- **Analytics:** Appointment records and recorded booking prices are used to calculate salon performance metrics, booking trends, estimated revenue, and rule-based business insights.

External service failures are handled separately from successfully saved appointment changes to improve application reliability.

## Current Limitations

### Google Sign-In

- Google sign-in is available for customer registration and authentication.
- Existing password-based accounts are not automatically linked to Google accounts.
- Changes to a Google account's email address are not currently supported. Sign-in is rejected and the stored BookEasy email remains unchanged to prevent stale-session identity issues.
- Password changes and password recovery are unavailable for Google-managed accounts.

### Notifications and Calendar Integration

- Email, SMS, and Google Calendar functionality depend on the corresponding external services being configured and available.
- A notification being accepted by an external provider does not guarantee final delivery to the customer.

### Salon Analytics

- Revenue statistics represent estimated revenue based on recorded appointment prices rather than confirmed financial transactions.
- Smart Salon Insights require sufficient appointment data before meaningful recommendations can be generated.
- Analytics currently support predefined 7-day and 30-day date ranges.

## Future Improvements

Although BookEasy provides a functional appointment booking and salon management system, several improvements could be considered in future development:

- **Appointment Reminders:** Send automated email or SMS reminders before scheduled appointments to reduce missed bookings.
- **Salon Owner Notifications:** Notify salon owners when customers book, reschedule, or cancel appointments.
- **Advanced Analytics:** Introduce custom date ranges, longer-term performance comparisons, customer retention statistics, and seasonal booking trends.
- **Analytics Reports:** Allow salon owners to export booking and estimated revenue reports.
- **Online Payments:** Introduce online payments or appointment deposits to reduce cancellations and missed appointments.
- **Staff Management:** Allow salons to manage multiple employees, individual schedules, and staff-specific appointment availability.
- **Accessibility and Mobile Experience:** Further improve responsive layouts, accessibility, and usability across different devices.
- **Expanded Automated Testing:** Increase browser-based testing coverage for visual consistency, service sorting, filtering, and complete user workflows.

## Project Repository

**GitHub Repository:** [https://github.com/preethi-ca/cmpt276-project](https://github.com/preethi-ca/cmpt276-project)

**Live Application:** [https://cmpt276-project-icc0.onrender.com](https://cmpt276-project-icc0.onrender.com)
