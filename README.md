#  Spring Boot: OAuth2 Social Login (Google & GitHub)

## Project Overview
This project implements **Single Sign-On (SSO)** using the OAuth2 protocol. Instead of asking users to create a new account, we "trust" their identity from Google or GitHub.



---

##  Technical Challenges & Solutions

### 1. The GitHub "Private Email" Problem
By default, GitHub's user API doesn't always return a primary email address if the user has it set to private.
* **The Fix**: In `CustomOAuth2UserService.java`, we implemented `fetchGithubEmail()`.
* **How it works**: After getting the initial access token, our app makes a second, manual REST call to `https://api.github.com/user/emails` using `RestTemplate` to grab the verified primary email.

### 2. Custom User Persistence
Usually, OAuth2 login is just for authentication. We took it further by persisting the user into our own database (`UserInfo` table).
* **The Benefit**: This allows us to assign local **Roles** (like `ROLE_USER`) and track when the user first joined, even if they logged in via a social provider.

### 3. Dynamic UI with Thymeleaf
The frontend uses Thymeleaf to detect which provider was used and display the correct styling (e.g., a dark badge for GitHub, a colorful one for Google).

---

##  Component Reference

### `CustomOAuth2UserService.java`
This is the heart of the login flow. It intercepts the user info from the social provider, extracts attributes like `avatar_url` and `email`, and checks if the user exists in our MySQL DB. If they are new, it "auto-registers" them.

### `SpringConfig.java`
Configures the security filter chain.
* `.oauth2Login()`: Tells Spring to enable the OAuth2 flow.
* `.userInfoEndpoint()`: Hooks in our custom service so we can save users to the database.

### `application.yml`
This is where you bridge your app with the "Real World."
> **Important**: You must replace `yourGitHubClientId` and `yourGoogleClientId` with actual values from the [GitHub Developer Settings](https://github.com/settings/developers) and [Google Cloud Console](https://console.cloud.google.com/).

---

## Key Concepts Explained Simply:
### UserInfo
- **OAuth2 Authentication with GitHub:**
- When a user logs in via **GitHub**, **GitHub** sends back user details (**name, email, id, avatar URL**).
- These details are stored in the UserInfo entity.
- The provider and providerId fields help distinguish between different **OAuth2 providers** (`GitHub, Google, etc.`).
- Roles:
  - Used for authorization.
  - Example: **ROLE_USER** → normal user, **ROLE_ADMIN** → admin access.
- **Avatar URL:**
- Lets you display the user’s **GitHub profile picture** in your app.

### UserRepository
- **JpaRepository<UserInfo, Long>:**
- Provides built-in **CRUD** methods: `save(), findById(), findAll(), deleteById(), etc`.
- **UserInfo** → entity type.
- **Long** → primary key type (id).
- **Custom Finder Method (findByEmail):**
  - **Spring Data JPA** parses the method name → auto-generates query.
  - No need to write SQL manually.
  - **Useful for OAuth2 login** → load user by email returned from GitHub.
- **Optional`<UserInfo>`:**
  - Prevents **NullPointerException**.
  - Forces you to handle the case where no user is found.

### CustomOAUth2UserService
- **DefaultOAuth2UserService:** Loads user info from `OAuth2 providers (GitHub, Google)`.
- **CustomOAuth2UserService:** Extends it to handle provider-specific quirks (like GitHub email).
- **fetchGithubEmail():** Calls **GitHub API** to retrieve user’s email (since GitHub doesn’t always return it in **OAuth2 response**).
  - Why this method exists:
    - GitHub’s OAuth2 response often does not include the user’s email.
    - You must call a separate API (`https://api.github.com/user/emails`) to fetch it.
  - **Headers:**
    - **Authorization:** `Bearer <token>` → proves identity.
    - **User-Agent** → GitHub requires it (any string works).
    - **Accept:** `application/json` → ensures JSON response.
  - **Response:**
    - GitHub returns a list of email objects.
    - Example:
      ```json
      [
      {
      "email": "harman@example.com",
      "primary": true,
      "verified": true,
      "visibility": "public"
      }
      ]
      ```
  - **Logic:**
    - If primary email exists → return it.
    - Else → return `first email` in list.
  - **Error Handling:**
    - If API call fails → log error and return null.


- **UserInfoRepository:** Saves new users into DB if they don’t already exist.
- **Roles:** Default role assigned → `ROLE_USER`.

### SecurityConfig
- **SecurityFilterChain:** Defines security rules for `HTTP requests`.
- **Public Endpoints:** `/`, `/oauth2/**`, `/login/**`, `/error` → accessible without login.
- **OAuth2 Login:**
  - Uses **GitHub/Google** (or other providers).
  - **On success** → redirects to `/welcome`.
  - **CustomOAuth2UserService** processes user info (saves new users in DB).
  - **Logout:** Redirects to `/` after logout.

### HomeController
- `@AuthenticationPrincipal` **OAuth2User principal:**
  - Injects the currently logged-in **OAuth2** user into the controller.
  - Instead of manually fetching the **Authentication object** from the **SecurityContextHolder**, Spring resolves this annotation automatically during the request, making your code cleaner and more readable.
  - > Note: While `@AuthenticationPrincipal` provides the user data,  `OAuth2AuthenticationToken` is used here to also capture the Provider ID (GitHub/Google).
- Contains attributes returned by the provider **(GitHub/Google)**.
- **Fallbacks for Attributes:**
  - **GitHub** → `login (username)`, `avatar_url` (profile picture).
  - **Google** → `name`, `picture`.
  - Ensures compatibility across providers.
- **Model Attributes:**
  - **name, avatar, provider** → passed to `welcome.html`.
  - **Thymeleaf** can display these values dynamically.

### OAuth2AuthenticationWithSpringAndGithubAndGoogleApplication
- **@SpringBootApplication:** Entry point → auto-configures everything.
- **SpringApplication.run():** Starts the app → loads beans, controllers, security config, and embedded Tomcat server.
- **RestTemplate Bean:**
  - Makes HTTP requests to external APIs.
  - Used here to fetch GitHub user `emails` (**since GitHub doesn’t always return email in OAuth2 response**).

### application.yaml
- **OAuth2 Registration (GitHub & Google):**
- Defines client credentials (client-id, client-secret).
- Sets scopes (permissions requested from provider).
- Configures redirect URI (where provider sends user after login).
- **Scopes:**
  - **GitHub** → `read:user`, `user:email`.
  - **Google** → `email`, `profile`.
  - These determine what user info your app can access.
- **Datasource:**
  - Connects Spring Boot to **MySQL** database.
  - Stores UserInfo entity (user details from **GitHub/Google**).
- JPA Hibernate ddl-auto:
  - **update** → automatically `creates/updates` tables based on entities.
  - Saves you from writing manual SQL schema.
- **show-sql**:
  - Prints SQL queries in logs → helps debug DB operations.
---

## Login via GitHub Flow
This is a sophisticated flow because GitHub requires an extra step to fetch a private email. Below is the complete visual and technical breakdown of how a user goes from clicking "Login with GitHub" to being saved in your MySQL database and redirected to the welcome page.

---

### **1. The OAuth2 Authorization Code Flow Diagram**
![img.png](images/img.png)
---

### **2. Detailed Step-by-Step Execution**

#### **Step A: The Redirection (Client Side)**

1. **User** clicks the link on your `index.html`: `<a href="/oauth2/authorization/github">`.
2. **`OAuth2AuthorizationRequestRedirectFilter`** (Spring Security Internal) intercepts this and redirects the user to **GitHub's Authorization Server**.
3. The user logs into GitHub and clicks "Authorize." GitHub redirects back to your app with a temporary **Authorization Code**.

#### **Step B: Token Exchange (Server Side)**

4. **`OAuth2LoginAuthenticationFilter`** receives the code at `/login/oauth2/code/github`.
5. Spring's internal `OAuth2LoginAuthenticationProvider` calls GitHub's Token Endpoint to exchange that code for an **Access Token**.

#### **Step C: The Custom User Processing (Your Logic)**

6. **`CustomOAuth2UserService.loadUser()`** is triggered.
* It calls `super.loadUser(userRequest)` to get the basic `OAuth2User` (name, id, avatar).
* **The Email Fetch:** It detects the email is `null`. It calls your private method **`fetchGithubEmail()`**.
* **`RestTemplate`** is used to call `https://api.github.com/user/emails` using the GitHub Access Token in the header.
* It parses the list and finds your **Primary, Verified Email**.


7. **Database Persistence:**
* **`UserInfoRepository.findByEmail(email)`** checks if you exist in MySQL.
* If **Optional.isEmpty()**, it uses the **Lombok @Builder** to create a **`UserInfo`** entity and calls **`userInfoRepository.save()`**.



#### **Step D: Success & Redirection**

8. The authentication is successful. Spring Security populates the **`SecurityContextHolder`**.
9. Because of `.defaultSuccessUrl("/welcome", true)` in your **`SecurityConfig`**, the user is redirected to the `/welcome` endpoint.

---

### **3. Class and Method Call Sequence**

| Order | Class | Method | Responsibility |
| --- | --- | --- | --- |
| **1** | `SecurityConfig` | `securityFilterChain()` | Configures the "Rules" (PermitAll vs Authenticated). |
| **2** | `CustomOAuth2UserService` | `loadUser()` | **Main Orchestrator:** Fetches data and saves user. |
| **3** | `CustomOAuth2UserService` | `fetchGithubEmail()` | Makes the external API call to GitHub for the email. |
| **4** | `RestTemplate` | `exchange()` | Executes the physical HTTP GET request to GitHub. |
| **5** | `UserInfoRepository` | `save()` | Persists the user to your Aiven MySQL database. |
| **6** | `HomeController` | `welcome()` | Receives the `OAuth2AuthenticationToken` and renders the UI. |

---

### **4. Key Component Roles**

* **`OAuth2AuthenticationToken`**: This is the "Passport" stored in the session. In your `HomeController`, it holds the `registrationId` (telling you it was "github") and the `principal` (containing the name and avatar).
* **`UserInfo` (Entity)**: Acts as the blueprint for your database table. Your code ensures that even though you log in via social media, you have a local record in your own DB.
* **`RestTemplate`**: Acting as your "Web Browser" inside the server to talk to GitHub's API.
* **`SecurityContextHolder`**: A thread-local storage that keeps the user "logged in" as the request moves through your filters to your controller.

---

### **5. Why the `OAuth2AuthenticationToken` change was vital?**

By using `OAuth2AuthenticationToken` instead of `@AuthenticationPrincipal` in your `welcome` method:

1. **Context:** You can call `getAuthorizedClientRegistrationId()`.
2. **Versatility:** You can easily tell Thymeleaf: "This user came from GitHub, show them a GitHub badge."
---
## Login via Google
The flow for **Google OAuth2** is nearly identical to GitHub, but with one key advantage: Google is an **OpenID Connect (OIDC)** provider. This means that unlike GitHub, Google typically provides the user's email directly in the first step (the ID Token), so you often don't need a separate API call.

Here is the complete visual and technical breakdown for the Google login flow.

---

### **1. The OAuth2/OIDC Authorization Flow Diagram**
![img_1.png](images/img_1.png)
---

### **2. Detailed Step-by-Step Execution**

#### **Step A: Redirection & Consent**

1. **User Action:** The user clicks the link: `<a href="/oauth2/authorization/google">`.
2. **Filter Interception:** The `OAuth2AuthorizationRequestRedirectFilter` intercepts the request and redirects the user's browser to **Google's OAuth 2.0 Server**.
3. **User Approval:** The user logs in with their Google account and sees the "Consent Screen" (asking for email and profile access).

#### **Step B: The Callback & Code Exchange**

4. **Redirect Back:** Google redirects the browser back to your app: `/login/oauth2/code/google?code=...&state=...`.
5. **Exchange:** The `OAuth2LoginAuthenticationFilter` catches this code and makes a **back-channel POST request** to Google's Token Endpoint to exchange the `code` for an **Access Token** and an **ID Token**.

#### **Step C: Loading User Details (Your Custom Service)**

6. **`CustomOAuth2UserService.loadUser()`** is called automatically.
7. **Attribute Extraction:**
* **Email:** Unlike GitHub, `oAuth2User.getAttribute("email")` is usually populated immediately.
* **Name:** Extracted from the `name` attribute.
* **Avatar:** Extracted from the `picture` attribute.
* **Provider ID:** Extracted from the `sub` (Subject) attribute, which is Google’s unique identifier for that user.


8. **Database Logic:**
* It calls `userInfoRepository.findByEmail(email)`.
* If the user is new, it builds the `UserInfo` entity and saves it to your MySQL database.



#### **Step D: Success Redirection**

9. The `Authentication` object is stored in the `SecurityContextHolder`.
10. The user is redirected to `/welcome`.

---

### **3. Class and Method Call Sequence**

| Order | Class | Method | Responsibility |
| --- | --- | --- | --- |
| **1** | `SecurityConfig` | `securityFilterChain()` | Registers your `CustomOAuth2UserService` to be used for OIDC/OAuth2. |
| **2** | `CustomOAuth2UserService` | `loadUser()` | **Main Logic:** Extracts Google attributes and saves the user to DB. |
| **3** | `UserInfoRepository` | `findByEmail()` | Checks if this Google account already exists in your MySQL table. |
| **4** | `UserInfoRepository` | `save()` | Creates a new record for the Google user if they are logging in for the first time. |
| **5** | `HomeController` | `welcome()` | Receives the `OAuth2AuthenticationToken` (now containing "google") and renders the profile. |

---

### **4. Why Google is different from GitHub**

| Feature | GitHub Flow | Google Flow |
| --- | --- | --- |
| **Protocol** | Standard OAuth 2.0 | OpenID Connect (OIDC) |
| **Email Fetching** | Needs a separate `RestTemplate` call. | Email is inside the `OAuth2User` attributes immediately. |
| **Unique Identifier** | `id` | `sub` |
| **Avatar Key** | `avatar_url` | `picture` |

### **5. Summary of Roles**

* **`CustomOAuth2UserService`**: Acts as a **Data Synchronizer**. It takes external data (from Google) and makes it internal (in your MySQL `user_info` table).
* **`OAuth2AuthenticationToken`**: In your controller, this token acts as the **Final Badge**. It proves the user is authenticated and specifically tells you `getAuthorizedClientRegistrationId()` is "google".

---
##  How to Setup
This guide will walk you through the process of obtaining **OAuth 2.0 Client IDs** and **Client Secrets** from GitHub and Google and integrating them into your Spring Boot application.

---

##  Prerequisites

* A **GitHub** account.
* A **Google** account.
* Your application must be running (or planned to run) on a specific URL (default for local development is `http://localhost:8080`).

---

## 1. GitHub Configuration

GitHub uses a simple OAuth 2.0 implementation. You need to register your application in your developer settings.

### **Steps to obtain credentials:**

1. Log in to [GitHub](https://github.com/).
2. Click your profile photo in the upper-right corner and select **Settings**.
3. In the left sidebar, click **Developer settings** (at the very bottom).
4. Select **OAuth Apps** and click **New OAuth App** (or **Register a new application**).
5. Fill in the details:
* **Application name:** `Your App Name`
* **Homepage URL:** `http://localhost:8080`
* **Authorization callback URL:** `http://localhost:8080/login/oauth2/code/github` **(CRITICAL: This must match exactly)**.


6. Click **Register application**.
7. Copy your **Client ID**.
8. Click **Generate a new client secret**, and copy it immediately. (You won't see it again!).

---

## 2. Google Configuration

Google uses OpenID Connect (OIDC). Configuration happens within the Google Cloud Console.

### **Steps to obtain credentials:**

1. Go to the [Google Cloud Console](https://console.cloud.google.com/).
2. Create a **New Project** (or select an existing one).
3. Navigate to **APIs & Services > OAuth consent screen**.
* Select **External** and click **Create**.
* Fill in the App name, User support email, and Developer contact info.
* Click **Save and Continue** (you can skip Scopes and Test Users for local dev).


4. Navigate to **APIs & Services > Credentials**.
5. Click **+ CREATE CREDENTIALS** and select **OAuth client ID**.
6. Select **Web application** as the application type.
7. Add the following:
* **Authorized JavaScript origins:** `http://localhost:8080`
* **Authorized redirect URIs:** `http://localhost:8080/login/oauth2/code/google`


8. Click **Create**. A dialog will appear with your **Client ID** and **Client Secret**. Copy them.

---

## 3. Integrating into Spring Boot

Add the credentials to your `src/main/resources/application.yml` file.

> ** Security Warning:** Never commit your actual secrets to a public repository. Use environment variables as shown below.

```yaml
spring:
  security:
    oauth2:
      client:
        registration:
          github:
            client-id: ${GITHUB_CLIENT_ID}
            client-secret: ${GITHUB_CLIENT_SECRET}
            scope:
              - read:user
              - user:email
            redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"
          google:
            client-id: ${GOOGLE_CLIENT_ID}
            client-secret: ${GOOGLE_CLIENT_SECRET}
            scope:
              - email
              - profile

```

---

## 4. How to set Environment Variables

To keep your secrets safe, set them on your machine instead of typing them into the code.

### **For Windows (PowerShell):**

```powershell
$Env:GITHUB_CLIENT_ID = "your_id_here"
$Env:GITHUB_CLIENT_SECRET = "your_secret_here"

```

### **For Linux/Mac (Terminal):**

```bash
export GITHUB_CLIENT_ID="your_id_here"
export GITHUB_CLIENT_SECRET="your_secret_here"

```

---

##  Troubleshooting

* **Redirect URI Mismatch:** Ensure the callback URL in GitHub/Google is exactly `http://localhost:8080/login/oauth2/code/<provider>`. A single missing slash will cause an error.
* **Null Email (GitHub):** Remember that GitHub users can have private emails. Your `CustomOAuth2UserService` should handle a second API call to `/user/emails` if needed.
* **SSL Errors:** If you are deploying to a server (like Aiven or AWS), ensure your redirect URIs use `https` instead of `http`.


1. **GitHub Setup**:
    - Register a "New OAuth App".
    - Homepage: `http://localhost:8080`
    - Callback URL: `http://localhost:8080/login/oauth2/code/github`
2. **Google Setup**:
    - Create credentials (OAuth Client ID).
    - Authorized Redirect URI: `http://localhost:8080/login/oauth2/code/google`
3. **Database**: The app uses an Aiven Cloud MySQL instance. Ensure your `datasource` credentials are correct.