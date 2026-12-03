# 'Dealt with it' — Microsoft Power Apps Migration & Deployment Guide

Migrating **Dealt with it** to a **Microsoft Power Apps Canvas App** running inside **Microsoft Teams** eliminates all 6 failure modes of a standalone mobile app on a standard Microsoft 365 Education (A1/A3/A5) licence:

1. **Runs Natively Inside Microsoft Teams**: One-click **"Publish to Teams"** pins the app directly to the Teams sidebar on desktop, iOS, and Android.
2. **Zero Entra ID / Admin Consent / Premium Webhook Blocks**: Uses the **Standard SharePoint Connector** (free in all Education licences) with automatic Microsoft 365 SSO (`User().Email` & `User().FullName`).
3. **Real Voice Dictation & Real Photo Uploads**: Uses native mobile voice dictation into `txtVoiceTranscript` and uploads binary photos directly into the SharePoint List row's native `Attachments` column.
4. **Native Offline Caching (`SaveData` & `LoadData`)**: Caches reports locally on the device when offline (`colOfflineQueue`) and automatically flushes them to the Microsoft List when `Connection.Connected` returns to `true`.
5. **Two-Way Sync with AI Hub**: Pulls the AI-extracted **4W-A+F** fields back from the **`Dealt With It`** Microsoft List (`Refresh('Dealt With It')`) so workers, Team Leads, and Admins see the AI Hub analysis live.
6. **True SharePoint Item-Level Security (RBAC)**: Combines SharePoint's native *"Read items that were created by the user"* setting with Power Automate's **"Grant access to an item or a folder"** action so Team Leads automatically gain read access to their team's rows without exposing the whole list.

---

## Step 1: Update Your Existing `Dealt With It` List & Add the 2 Companion Lists

See **`/powerapps/lists/MS_LIST_SCHEMA_CHANGES.md`** for full details and internal column names.

### List 1: `Dealt With It` (Your Existing Main Incidents List)

Your existing **`Dealt With It`** Microsoft List already has the first **8 columns** below. Simply add the **5 new columns** marked **[NEW — ADD THIS]** so the list supports **+F (Further Action)**, **AI Hub loop protection**, and **3-tier RBAC**:

| Column Name | Status | Type | Settings / Values |
| :--- | :--- | :--- | :--- |
| `Title` | **Existing** | Single line of text | Timestamp ID (`YYYYMMDD-HHMM-xxxx`, e.g., `20260907-0932-2076`) |
| `Telegram Sender` | **Existing** | Single line of text | Reporter's Display Name (`User().FullName` or Telegram user) |
| `Full Transcript` | **Existing** | Multiple lines of text | Raw voice transcript submitted by the worker |
| `Who` | **Existing** | Single line of text | Populated by AI Hub (4W-A+F) |
| `Where` | **Existing** | Single line of text | Populated by AI Hub (4W-A+F) |
| `What` | **Existing** | Multiple lines of text | Populated by AI Hub (4W-A+F) |
| `When` | **Existing** | Single line of text | Populated by AI Hub (4W-A+F) |
| `Action Taken` | **Existing** | Multiple lines of text | Populated by AI Hub (4W-A+F) |
| **`Further Action Required`** | **[NEW — ADD THIS]** | **Yes/No** | Default: `No` — Populated by AI Hub (`+F` flag) |
| **`Further Action`** | **[NEW — ADD THIS]** | **Multiple lines of text** | Populated by AI Hub (`+F` follow-up description, owner & priority) |
| **`Reporter Email`** | **[NEW — ADD THIS]** | **Single line of text** | Stores `Lower(User().Email)` for `MY_REPORTS` RBAC filtering |
| **`Team`** | **[NEW — ADD THIS]** | **Single line of text** | Stores department/team (e.g., `Estates & Facilities`) for `TEAM_REPORTS` RBAC |
| **`AI Processed`** | **[NEW — ADD THIS]** | **Yes/No** | Default: `No` — Set to `Yes` by Power Automate after AI Hub completes |
| *(Attachments)* | **Existing (Built-in)** | SharePoint Attachments | Enabled by default on all MS Lists (stores incident photos) |

> **Lock Down List Security (Optional but Recommended for Strict Privacy)**:
> Go to **List Settings** → **Advanced Settings** → **Item-level Permissions**:
> - Under *Read access*, select **"Read items that were created by the user"**.
> - *(Site Owners/Admins can still read all items, Workers can only read their own items, and Power Automate will automatically grant Team Leads read access to their team's items in Step 3 below!)*

---

### List 2: `Dealt_With_It_Users` (Access Levels, Roles & Active Directory)
*(Import in 1 click from `/powerapps/lists/Dealt_With_It_Users_Template.csv` — Auto-populated from all current users set up in the MS 365 instance on first run and updated on every sync)*

| Column Name | Type | Settings / Values |
| :--- | :--- | :--- |
| `Title` | Single line of text | User's Display Name |
| `UserEmail` | Single line of text | User's Microsoft 365 Email (lowercase) |
| `AccessLevel` | Choice | **`Reporter`**, **`School`**, **`College`** *(Controls report visibility scope; only changeable by Admins)* |
| `UserRole` | Choice | **`Admin`**, **`Reporter`** *(Controls Administrator access to the Settings page)* |
| `Active` | Yes/No | **`Yes`** / **`No`** *(Only `Active = Yes` users can submit or see reports; users deleted from the MS instance are changed to `Active = No`, never deleted)* |
| `AssignedTeam` | Single line of text | School / Department (e.g., `School of Science & Estates`) |

---

### List 3: `Dealt_With_It_OrgConfig` (Dynamic Branding & Settings)
*(Import in 1 click from `/powerapps/lists/Dealt_With_It_OrgConfig_Template.csv`)*

| Column Name | Type | Settings / Values |
| :--- | :--- | :--- |
| `Title` | Single line of text | Config ID (e.g. `default`) |
| `OrgName` | Single line of text | e.g., `College Health & Safety` |
| `Tagline` | Single line of text | e.g., `Proactive Safety • Dealt With It` |
| `BrandColorHex` | Single line of text | e.g., `#5B5FC7` |
| `TeamsChannelName` | Single line of text | e.g., `Health & Safety Alerts` |
| `IsActive` | Yes/No | Set to `Yes` on the active row |

---

## Step 2: Import / Paste the Power Apps YAML Code

The complete Power Apps Canvas App code is saved in **`/powerapps/DealtWithIt_CanvasApp.pa.yaml`** and is already mapped to your exact `'Dealt With It'` column names.

1. Go to **Power Apps Studio** (`https://make.powerapps.com`).
2. Click **Create** → **Blank app** → **Blank canvas app** → Choose **Phone** format → Name it **`Dealt with it`**.
3. In the left sidebar, click **Data** (cylinder icon) → **+ Add data** → **SharePoint** → Connect your SharePoint site and check:
   - `Dealt With It`
   - `Dealt_With_It_Users`
   - `Dealt_With_It_OrgConfig`
4. Enable Offline Support in Power Apps Studio:
   - Click **Settings** (top bar) → **Updates** → Search for **Offline** and ensure `SaveData`/`LoadData` is active (enabled by default for mobile/Teams).
5. Paste the YAML Code:
   - Open `/powerapps/DealtWithIt_CanvasApp.pa.yaml`.
   - Copy the `OnStart` formula into **App** → **OnStart** in Power Apps Studio (then right-click **App** in Tree View and click **Run OnStart**).
   - Right-click **Screen1** in the Tree View → click **Paste code** to create the controls from `scrLogIncident`, `scrReportsHub`, and `scrAdminSettings`.
6. Wire the Photo Attachment Control:
   - On `frmPhotoAttachments` (Edit Form connected to `'Dealt With It'`), click **Edit fields** and keep only the **`Attachments`** field. On mobile/Teams, tapping *Attach file* opens the phone's Camera or Photo Library directly.

---

## Step 3: Add the `'School'` Access Level Row-Permission Step in Power Automate

To allow users with the **`School`** access level to see all reports for their `Team` (School/Department) even when SharePoint's *"Read items that were created by the user"* is turned on, add these 2 standard SharePoint steps right after **Update item** in your Power Automate flow (`POWER_AUTOMATE_AND_AI_HUB_SETUP.md`):

1. **Action 5 — SharePoint: *Get items*** (Find `School` access-level users for this incident's School/Department):
   - **Site Address**: Your SharePoint Site
   - **List Name**: `Dealt_With_It_Users`
   - **Filter Query**:
     ```text
     AssignedTeam eq '@{triggerOutputs()?['body/Team']}' and Role eq 'School'
     ```
2. **Action 6 — SharePoint: *Grant access to an item or a folder*** (inside an *Apply to each* loop over the returned `School` users):
   - **Site Address**: Your SharePoint Site
   - **List or Library Name**: `Dealt With It`
   - **Id**: `@{triggerOutputs()?['body/ID']}`
   - **Recipients**: `@{items('Apply_to_each')?['UserEmail']}`
   - **Roles**: `Can view`

---

## Step 4: Publish Directly to Microsoft Teams

1. In Power Apps Studio, click **Save** and then click the **Publish** button (top-right corner).
2. On the Publish dialog, click **Publish to Teams**:
   - Click **Next** → Click **+ Add to a team** (to add it as a tab inside your Safety channel) OR click **Download app** (`.zip` Teams package) to upload it to your **Teams Apps → Manage your apps → Upload an app** for personal sidebar access.
