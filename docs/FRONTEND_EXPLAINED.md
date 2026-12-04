# AssetSphere Frontend — A Very Simple, Detailed Guide

**Company:** Webkorps  
**Application:** AssetSphere  
**Who this guide is for:** Someone learning how websites work, including someone new to JavaScript, CSS, and Nginx.

This guide describes the frontend files that are actually in this AssetSphere project. It explains what each part does, why it is used, and how a screen gets information from the Java backend. It does not assume that you already know web development.

## 1. The shortest explanation

The frontend is the part of AssetSphere that a person sees and uses in a web browser.

The browser receives HTML, CSS, and JavaScript from the Java application:

- **HTML** describes what is on the page: headings, buttons, forms, tables, and links.
- **CSS** controls how those things look: colors, spacing, sizes, layout, and mobile behavior.
- **JavaScript**, often shortened to JS, makes the page react: it listens for clicks, sends requests to Java, and updates the screen.
- **Thymeleaf** is a Java-side tool that can put real data into an HTML page before the browser receives it.
- **Spring Boot** runs the Java application. In this project it serves the HTML pages, CSS, and JavaScript as well as the API.

AssetSphere has two frontend styles:

1. Older, full-page screens use Thymeleaf. Java prepares a page and sends the whole page to the browser.
2. The main /workspace screen uses one HTML shell. JavaScript fills the shell with the current screen and asks the Java API for data. This is similar to a single-page application, but it is built with plain JavaScript rather than React, Vue, or Angular.

There is **no Nginx configuration or Nginx service in this project**. Nginx is a separate web server that can be put in front of an application later. AssetSphere currently serves itself through Spring Boot.

## 2. A simple picture of the parts

Think of a restaurant:

- The **browser** is the customer.
- The **frontend** is the menu and the counter where the customer chooses something.
- The **API** is the order desk that accepts a request.
- The **Java services** are the kitchen rules that decide how the order should be prepared.
- The **database** is the store room where the records are kept.
- **Nginx**, if added, is like a person at the front entrance who directs visitors to the right room. It does not cook the order or decide the business rules.

Here is the real request path in AssetSphere:

~~~mermaid
flowchart LR
    P[Person] --> B[Browser]
    B -->|current: GET /workspace| S[Spring Boot]
    S -->|workspace.html| B
    B -->|GET /js and /css files| S
    B -->|JavaScript asks for data| A[Spring API /api/v1]
    A --> SV[Java controller and service]
    SV --> R[Java repository]
    R --> DB[(MySQL)]
    DB --> R --> SV -->|JSON answer| A
    A --> B
    B -->|JavaScript redraws part of page| P
    B -. "optional front door" .-> N[Nginx, not currently used]
    N -.-> S
~~~

The API is a set of URLs the browser can ask for. For example, the workspace can ask for employee records or the current user's notifications. The browser and Java usually exchange data in **JSON**, a simple text format made of named values and lists.

## 3. Where the frontend files live

The following files were found in the application:

| Project location | What it contains |
|---|---|
| `src/main/resources/templates/` | HTML page templates, including the login page, workspace, admin and operations pages |
| `src/main/resources/templates/fragments/nav.html` | A reusable navigation section for older full-page screens |
| `src/main/resources/templates/assets/` | The older asset list, asset form, and asset detail templates |
| `src/main/resources/static/js/api.js` | Shared helper for sending requests to the Java API |
| `src/main/resources/static/js/app.js` | JavaScript for login, registration, and logout forms |
| `src/main/resources/static/js/workspace.js` | Main workspace navigation, tables, dialogs, actions, and page rendering |
| `src/main/resources/static/css/app.css` | Appearance rules for the older screens |
| `src/main/resources/static/css/workspace.css` | Appearance rules for the newer workspace |

Spring Boot normally serves files placed under its static resources folder as web files. That is why the browser can request paths such as `/js/workspace.js` and `/css/workspace.css` from the same application. [Spring Boot's web reference](https://docs.spring.io/spring-boot/3.5/reference/web/servlet.html) describes this default behavior.

There is no `package.json`, React/Vue/Angular project, or separate JavaScript build step in the project. The frontend files are served as they are from the Java application. The Maven project brings in Thymeleaf for page templates.

## 4. HTML: the page's structure

HTML tells the browser what objects to display. A small example could say “show a heading, then a form with a name field and a Save button.”

AssetSphere's `workspace.html` is the starting shell for the newer workspace. It contains:

- the page title and mobile-screen settings;
- an empty area called `workspace-root` which JavaScript fills;
- a popup dialog area used for create and edit forms;
- a toast area for short success or error messages;
- links to the local workspace CSS;
- script tags for `api.js` and then `workspace.js`.

The scripts use the HTML `defer` setting. In simple terms, the browser first reads the page structure and then runs those scripts in their listed order. `workspace.js` can use the shared API helper because `api.js` is listed first.

The other templates include pages such as `login.html`, `register.html`, `admin.html`, `allocations.html`, `licenses.html`, `maintenance.html`, `procurement.html`, `providers.html`, and asset list/form/detail pages. Some of these are older full-page screens. Their controller methods return a template name; for example, the workspace controller returns the `workspace` template for `/workspace`.

### What Thymeleaf means

Thymeleaf is a template tool that runs in Java before HTML is sent to the browser. A template can contain a placeholder for an employee name or a list of assets. Java supplies the values, Thymeleaf puts them into the page, and the browser receives finished HTML.

In this project, some older screens use Thymeleaf and server-rendered forms. The workspace shell also has Thymeleaf available for URL handling, but most of its tables and page content are assembled later by JavaScript.

Why use Thymeleaf here? It lets a Java team keep small or older screens in the same application without creating and deploying a second frontend server. It is also useful when a page should be created on the server and sent complete to the browser. The official [Thymeleaf tutorial](https://www.thymeleaf.org/doc/tutorials/3.1/usingthymeleaf.html) explains server-side templates and its HTML attributes.

## 5. CSS: the page's appearance

CSS means **Cascading Style Sheets**. It describes the visual rules for HTML. For example: “make the background pale gray,” “make this button blue,” or “put the navigation on the left.”

The newer workspace has a light theme. Its CSS defines shared colors for text, backgrounds, borders, success, warnings, and errors. It styles the sidebar, top bar, cards, tables, buttons, forms, dialogs, notifications, and messages.

The workspace stylesheet also has screen-width rules:

- At about 1120 pixels wide, dashboard cards use fewer columns.
- At about 820 pixels wide, the sidebar becomes a slide-out menu and the main page uses the full width.
- At about 560 pixels wide, forms and page headings become narrower and stack more naturally.

Those rules let a desktop layout adapt to a tablet or phone. This is called **responsive design**.

The old pages use `app.css`; the workspace uses `workspace.css`. Keeping two style files reflects the two page styles that currently exist.

### Bootstrap and icons

The workspace HTML loads Bootstrap 5.3.3 CSS and Bootstrap Icons 1.11.3 from jsDelivr, an external content delivery network (CDN). It also loads the DM Sans and Manrope fonts from Google Fonts.

Bootstrap supplies ready-made styling classes for common items such as buttons, forms, and spacing. Bootstrap Icons supplies the small pictures used in the navigation and buttons. The project still has its own CSS to give the interface its AssetSphere colors and layout.

Because these three resources come from outside the application, a browser needs internet access to load them. If the CDN or Google Fonts cannot be reached, the app's Java code and local JavaScript are still on the server, but the workspace may look less polished: some fonts, icons, or Bootstrap styling may be missing. The project does not currently include local copies of those external files.

## 6. JavaScript: how the page responds

JavaScript is a programming language that runs in the browser. The browser runs it on the user's computer. It can notice that someone clicked a button, ask the server for information, and change the page without downloading a completely new page. [MDN's JavaScript guide](https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Scripting/What_is_JavaScript) introduces this kind of webpage behavior.

AssetSphere uses **plain or vanilla JavaScript**. That means it does not use a large frontend framework such as React, Vue, or Angular to build the workspace.

The project has three main JavaScript files:

### `api.js` — the shared messenger

The workspace and login code should not each have to invent their own way to talk to Java. `api.js` provides shared methods to read, create, update, delete, and download data.

For example, another script can ask it to “get employees” or “post a new department.” This helper then:

1. Builds a URL under `/api/v1`.
2. Sends a browser `fetch` request to that URL.
3. Includes same-site browser cookies.
4. Converts JavaScript objects into JSON for the server.
5. Reads JSON or text from the server's answer.
6. Turns common errors into a clearer message for the screen.
7. Tries to refresh the login session once after an expired-login response.

For actions that change data (POST, PUT, PATCH, and DELETE), it also obtains an anti-forgery token if needed and sends it in the `X-XSRF-TOKEN` request header. This is an extra check that helps protect the site from another website secretly submitting an action as the logged-in user.

The helper has a download feature too. It receives a file, temporarily gives it to the browser as a downloadable object, and starts a download. This is used for report exports.

### `app.js` — login, registration, and logout behavior

This file looks for the login and registration forms in the HTML. When someone submits one, it prevents the browser's default page reload, checks the form, sends the values to the Java API, and shows any error returned by the server.

On successful login or registration, it sends the browser to `/workspace`. Logout sends a request to the server and then sends the browser to `/login`.

Some validation happens in the browser, such as checking that the two registration passwords match. This gives fast feedback, but it is not a security boundary: Java must validate the data again because a person can bypass browser checks.

### `workspace.js` — the main application screen

This is the largest frontend file. It acts like a small screen manager:

- It builds the Webkorps AssetSphere sidebar and top bar.
- It decides which page should be shown inside the workspace.
- It asks the API for data.
- It turns records into cards and tables.
- It opens reusable dialogs for forms.
- It sends a request when a form is saved or an action button is clicked.
- It refreshes the affected screen and displays a message.

The code uses a group of page descriptions, form descriptions, and table descriptions. Think of these as recipes. A department form recipe says which fields to show and which API address to use. The shared form code uses that recipe to draw the form. This avoids having to write a completely separate form engine for every record type.

The workspace also keeps short-lived screen information in JavaScript memory, such as the current page, search text, and which page of a table is open. This is for the current browser page; it is not the application's long-term database.

## 7. How workspace navigation works

The workspace menu uses the part of the web address after a `#`, for example `http://localhost:8084/workspace#employees`. This is called a URL fragment.

When a person chooses Employees, JavaScript changes the fragment and renders the employee screen inside the existing workspace. The browser does not ask Java to send a brand-new HTML page for every menu click. The data for the selected screen still comes from the API.

This gives the feeling of a single application with a steady sidebar and header. It is called **single-page-application-like** because the main shell stays loaded while its inner content changes. AssetSphere is not a separately compiled React or Angular application; it is a Thymeleaf shell plus plain JavaScript.

If a page is refreshed, the shell loads again and JavaScript reads the fragment to choose the screen. A URL fragment is also useful for bookmarking or sharing a location in the workspace.

## 8. What screens are represented in the workspace

The workspace's navigation definitions include these areas. What a person sees depends on their account role and permissions.

| Area | What it is for |
|---|---|
| Overview | A dashboard summary and operational items |
| My equipment | An employee's own profile and assigned equipment |
| Asset inventory | Search and manage company assets |
| Assignments and returns | Assign equipment and record its return |
| Categories, brands, asset models | Maintain lists used to describe assets |
| Employees and departments | Maintain people and organization records |
| Designations and locations | Maintain employee and asset reference lists |
| Vendors | Maintain suppliers or service providers |
| Maintenance | Schedule work, then complete or cancel it |
| Software licenses | Track licenses, available seats, assignments, and released seats |
| Warranty & AMC | View upcoming coverage expirations |
| Procurement and approvals | Request purchases and review pending decisions |
| Purchase orders | Track approved orders and record received items |
| Depreciation | View values and configure asset depreciation |
| Disposals | Request asset disposal and review decisions |
| Reports & exports | Download the reports made available by Java |
| Notifications | Read operational reminders |
| Audit log | Review audit records when the account has access |
| Users & roles | Manage user accounts, roles, and permissions |

“Provider” is named **Vendors** in the current workspace menu. There is also an older `providers.html` template.

The JavaScript checks role and permission values to hide links and buttons a user should not need. This keeps the screen less confusing. It is only a user-interface convenience: the Java backend must and does make the real access decision when an API or page is requested. Hiding a button is not a security lock, because browser code can be inspected or changed by its user.

## 9. One complete example: loading the Employees screen

Here is the journey in simple steps:

1. The browser has already loaded `/workspace`.
2. The user selects Employees in the sidebar.
3. JavaScript sees the click and changes the address fragment to `#employees`.
4. `workspace.js` chooses the Employees page renderer.
5. That renderer calls the shared API helper to request employee data.
6. The browser sends a same-origin HTTP request to a URL under `/api/v1`, along with the app's login cookie.
7. Spring Security checks whether the login is valid and the Java API checks permission.
8. A Java controller passes the work to a Java service. The service and repository read the database.
9. Java returns the result as JSON.
10. JavaScript turns the returned employee records into HTML table rows and places them in the page.
11. The person sees the results without a whole-page reload.

When the person creates an employee, the path is similar, but the browser sends the form values as JSON using POST. The Java side validates and saves them. The browser shows a success or error message and reloads the displayed records.

## 10. One complete example: logging in

1. The browser shows `login.html`.
2. The person enters a username and password.
3. `app.js` listens for the form submission and checks the browser's basic form rules.
4. `api.js` sends the values to the login API.
5. Java verifies the details. If accepted, it returns an answer and sets access and refresh cookies.
6. The browser saves the cookies and JavaScript redirects to `/workspace`.
7. The workspace asks the API for `/auth/me` to learn the signed-in user's name, roles, and permissions.
8. The workspace displays links suited to that user.

The access and refresh cookies are marked HttpOnly by the Java authentication code, which means ordinary page JavaScript cannot read those cookies with `document.cookie`. The browser can still send them to the same application. The code in `app.js` does not save JWTs into localStorage or sessionStorage. The login API response also includes token fields in its JSON answer, but `app.js` ignores that returned object and relies on the cookies for later requests.

The anti-forgery token has a different job. The browser code reads the `XSRF-TOKEN` cookie and sends that value in a header for actions that change data. In short: the login cookie says who the browser is logged in as; the anti-forgery token helps prove that a data-changing request came from this app's page.

If a request says the login has expired, `api.js` tries one refresh request. If that does not restore the session, it notifies the workspace, which sends the person back to login.

## 11. Forms, buttons, and messages

The workspace has a shared dialog used for many add and edit forms. JavaScript opens the dialog, makes the fields for that type of record, and sends the completed values to the endpoint in that form's recipe.

Buttons use action names stored in HTML attributes. One shared click handler reads the action name and decides what to do. Examples in the code include completing or cancelling maintenance, releasing a license seat, approving or rejecting a purchase, approving or rejecting a disposal, marking a notification as read, and signing out.

Some important actions ask the user to confirm before the request is sent. After the server answers, the page shows a short success or error toast. If data could have changed, the screen loads fresh data so the user sees the saved result.

The API helper turns common server problems into readable messages. For example, not signed in, forbidden, missing record, conflicting record, and invalid fields are handled differently. When the network is unavailable or a request fails, the workspace can display an error panel and a Try again button.

## 12. Important safety details

These details explain why the frontend and backend both matter:

- **The browser is under the user's control.** A user can inspect or change JavaScript. Therefore the Java backend must check permissions and validate every important value.
- **Browser validation is for convenience.** It catches simple mistakes early, but it cannot replace Java validation.
- **The workspace escapes text before placing it into HTML.** Its `escapeHtml` helper replaces special characters so a name or note is treated as text rather than as executable HTML. This helps prevent a malicious value from injecting code into the page.
- **The browser does not contain the JWT signing secret.** That secret belongs on the server.
- **The frontend uses same-origin requests.** The page and the API use the same host and port, so the browser can send the application's cookies without the frontend being hosted on a separate domain.
- **The API response is the real result.** A success-looking button animation cannot prove that a database save worked; the page uses the server response and refreshes data.

## 13. Nginx in very simple words

### What is Nginx?

Nginx (said like “engine-ex”) is a separate web server program. It can accept visitors from the internet and pass their requests to another program, such as AssetSphere's Spring Boot app. It can also serve static files or act as a reverse proxy. The official [Nginx beginner guide](https://nginx.org/en/docs/beginners_guide.html) explains these jobs.

A **reverse proxy** is a middle person:

1. A browser asks for `https://company.example.com`.
2. Nginx receives the request.
3. It forwards the request to the application, such as Spring Boot on a private port.
4. Spring Boot does the Java and database work.
5. Nginx sends Spring Boot's answer back to the browser.

### Does AssetSphere use Nginx now?

No Nginx configuration, Nginx container, or Nginx service was found in the AssetSphere source, Dockerfile, or Compose setup. The Docker image runs the Java JAR. Docker Compose publishes the app on port 8084. Spring Boot serves the HTML, CSS, JavaScript, and API.

So, for local work, Nginx is not needed. The browser can connect directly to `http://localhost:8084`.

### Why might a company add Nginx later?

For a public production website, Nginx is often placed in front of the Java app. A company may choose it to:

- accept normal secure web traffic on ports 443 and 80;
- manage HTTPS certificates at one public entry point;
- forward app traffic to Spring Boot without exposing the app port directly;
- route different web addresses to different applications;
- serve static files or apply request-size and timeout rules.

Those are possible future uses, not features configured in this project. Nginx does not replace the Java app, API, or database. It does not know AssetSphere's business rules and should not approve purchases or decide who can assign an asset. Spring Security and the Java backend remain responsible for those decisions.

## 14. Why this frontend design was chosen

| Choice in this project | Why it is practical here | When it is useful |
|---|---|---|
| Thymeleaf templates | Keeps server-rendered pages in the same Java app | Small pages, forms, or teams that want Java to prepare a complete page |
| Plain JavaScript | No extra frontend framework or build setup is needed | A modest interface where a team wants direct control and fewer moving parts |
| One workspace shell | Sidebar and header stay in place while inner content changes | Admin tools with many related screens |
| Shared API helper | Login, pages, and forms reuse the same request and error rules | Any app that talks to its backend from browser code |
| CSS plus Bootstrap | Custom brand look with reusable common layout and form styles | A team that wants a consistent interface without writing every basic style |
| Same Spring Boot application | One app serves pages, scripts, styles, API, and Java business logic | A small or medium deployment that values simpler packaging |
| Optional Nginx, not required | Fewer services to configure for local development | A public deployment may use it as a front door and reverse proxy |

These choices reduce the number of separate projects and services that must be built and started. A large frontend team might choose React or Vue and deploy the frontend separately. That can be a good choice too, but it adds a separate build and deployment path. AssetSphere does not currently have that separate frontend architecture.

## 15. What is not present or cannot be verified from this code

- There is no Nginx setup in the checked project files.
- There is no React, Vue, or Angular frontend and no Node-based build configuration.
- There is no JavaScript-specific unit-test setup or browser automation test suite visible in `src/test`; the tests found there are Java tests.
- There is no local copy of Bootstrap, Bootstrap Icons, or Google Fonts in the static folder; the workspace loads them from internet CDNs.
- Source inspection explains the intended request paths, but it does not prove that every button succeeds against a running database. That also depends on a running app, valid account permissions, correct database contents, and working API responses.
- This guide describes the frontend files present in the checked AssetSphere project. It does not claim that every older template is used in the main workspace.

## 16. A beginner's map for reading the code

If you want to follow one screen in the code, use this order:

1. Open `src/main/resources/templates/workspace.html` to see the workspace shell.
2. Open `src/main/resources/static/js/workspace.js` and look near the top for the page and menu names.
3. Search in that file for the screen's render function, such as the employee or license renderer.
4. Find the `api` call inside that renderer. It shows which API address supplies the data.
5. Open `src/main/resources/static/js/api.js` to see how that request is sent and how errors are read.
6. Open `src/main/java/com/assetsphere/web/` to find the Java controller for that API address.
7. Follow the controller into its service and repository to see how Java reads or changes the database.
8. Return to `src/main/resources/static/css/workspace.css` to see how the screen is styled.

### A few words to remember

- **Browser:** the app where a person opens the website, such as Chrome or Edge.
- **Server:** the computer program that answers the browser; here it is AssetSphere running on Spring Boot.
- **Request:** a message asking the server to show or change something.
- **Response:** the server's answer.
- **API:** a set of request addresses used by the frontend and backend to exchange data.
- **JSON:** a text shape used for sending named data and lists.
- **Template:** an HTML page with places Java can fill in.
- **Responsive:** the page changes its layout for a narrow screen.
- **CDN:** another server on the internet that supplies common files such as fonts and icons.
- **Nginx:** an optional web server that can stand in front of Spring Boot and pass requests to it.

## 17. Official learning links

- [MDN: What is JavaScript?](https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Scripting/What_is_JavaScript)
- [Thymeleaf: Using Thymeleaf](https://www.thymeleaf.org/doc/tutorials/3.1/usingthymeleaf.html)
- [Spring Boot: Servlet web applications and static content](https://docs.spring.io/spring-boot/3.5/reference/web/servlet.html)
- [Nginx: Beginner's Guide](https://nginx.org/en/docs/beginners_guide.html)
