# Configuring Microsoft Power Apps Dataverse & SharePoint Connectors for the `'Dealt With It'` MS List

When connecting a **Power Apps Canvas App** to your **`Dealt With It`** Microsoft List (SharePoint Online backend), there are **two architectural paths** depending on your Microsoft 365 Education licensing and whether you are using **Dataverse Virtual Tables (Virtual Connector Provider)** or the **Direct SharePoint Standard Connector**:

| Architecture | How It Works | Licensing Requirement | Best For |
| :--- | :--- | :--- | :--- |
| **Path A: Dataverse Virtual Table mapped to SharePoint / MS List** *(Virtual Connector Provider)* | Creates a **Dataverse Virtual Table** (`crXXX_dealtwithit`) that wraps your **`Dealt With It`** Microsoft List in real time. Power Apps talks to **Microsoft Dataverse**, and Dataverse translates every read/write (`Patch`, `Filter`, `Refresh`) directly to your MS List. | Power Apps Premium / Per-App plan, or Dataverse capacity (Note: Dataverse for Teams supports standard tables, while external SharePoint Virtual Tables require full Dataverse environment access). | Organizations standardizing on Dataverse schemas, Model-Driven Apps, or Dataverse security roles while keeping data inside an existing Microsoft List. |
| **Path B: Direct SharePoint Standard Connector** *(Included in M365 Education A1/A3/A5)* | Power Apps connects directly to the **`Dealt With It`** Microsoft List via the built-in SharePoint connector (`'Dealt With It'`), while **AI Hub** (which stores its prompt definitions in Dataverse) is triggered via Power Automate. | **Included free** in standard Microsoft 365 Education (A1/A3/A5) licences. | Zero-cost deployment in standard Education tenants without requiring Premium Power Apps licences for end users. |

This guide covers **both** configurations step by step, with exact column-level mappings for your **`Dealt With It`** list.

---

## Part 1: Prerequisite — Verify the 13 Columns in Your `'Dealt With It'` MS List

Before creating the connector or Virtual Table, ensure your **`Dealt With It`** Microsoft List has all **13 columns** (your 8 existing columns + the 5 new columns for `+F` and RBAC):

| # | MS List Display Name | SharePoint Internal Name | Data Type | Used By |
| :- | :--- | :--- | :--- | :--- |
| 1 | `Title` | `Title` | Single line of text *(Required)* | Timestamp ID (`YYYYMMDD-HHMM-xxxx`) |
| 2 | `Telegram Sender` | `Telegram_x0020_Sender` | Single line of text | Reporter Display Name |
| 3 | `Full Transcript` | `Full_x0020_Transcript` | Multiple lines of text *(Plain text)* | Raw voice transcript |
| 4 | `Who` | `Who` | Single line of text | 4W-A+F (AI Hub output) |
| 5 | `Where` | `Where` | Single line of text | 4W-A+F (AI Hub output) |
| 6 | `What` | `What` | Multiple lines of text *(Plain text)* | 4W-A+F (AI Hub output) |
| 7 | `When` | `When` | Single line of text | 4W-A+F (AI Hub output) |
| 8 | `Action Taken` | `Action_x0020_Taken` | Multiple lines of text *(Plain text)* | 4W-A+F (AI Hub output) |
| 9 | `Further Action Required` | `Further_x0020_Action_x0020_Required` | Yes/No *(Boolean, Default: No)* | `+F` Flag (AI Hub output) |
| 10 | `Further Action` | `Further_x0020_Action` | Multiple lines of text *(Plain text)* | `+F` Details, Owner & Priority |
| 11 | `Reporter Email` | `Reporter_x0020_Email` | Single line of text | RBAC (`MY_REPORTS` filter) |
| 12 | `Team` | `Team` | Single line of text | RBAC (`TEAM_REPORTS` filter) |
| 13 | `AI Processed` | `AI_x0020_Processed` | Yes/No *(Boolean, Default: No)* | Power Automate loop guard |

> **Critical Tip for Dataverse Virtual Tables**: Ensure all **Multiple lines of text** columns (`Full Transcript`, `What`, `Action Taken`, `Further Action`) have **"Use enhanced rich text"** set to **Off (Plain text)** in Microsoft List Column Settings. Dataverse Virtual Tables map Plain Text multiline fields cleanly without HTML `<div>` wrapper tags.

---

## Part 2: Path A — Configuring a Dataverse Virtual Table Backed by Your `'Dealt With It'` MS List

Microsoft Dataverse includes the **Virtual Connector Provider for SharePoint**, which lets you expose a Microsoft List as a native **Dataverse Virtual Table**. Two-way synchronization is instantaneous because no data is copied—every create, read, or update in Dataverse executes live against the underlying Microsoft List.

### Step 1: Create the SharePoint Connection & Connection Reference in Dataverse

1. Sign in to **Power Apps Maker Portal** (`https://make.powerapps.com`) and select your target **Environment** (top-right).
2. In the left navigation pane, click **Tables** → click **+ New table** → select **New table from external data**.
3. Under **Select a connection**, choose **SharePoint**:
   - If no SharePoint connection is listed, click **+ New connection** → select **SharePoint** → choose **Connect directly (cloud services)** → click **Create** and sign in with your Microsoft 365 account.
   - Return to the wizard and click **Refresh** so your new SharePoint connection appears.
4. Click **Next**.

### Step 2: Point Dataverse to Your SharePoint Site & `'Dealt With It'` List

1. **Enter SharePoint URL**: Paste the URL of the SharePoint site hosting your list (e.g., `https://yourtenant.sharepoint.com/sites/SafetyAndEstates`) or select it from **Recent sites**, then click **Next**.
2. **Select Data / List**:
   - Check the box next to **`Dealt With It`**.
   - Check the box **"Configure table and column names that will be used in Dataverse"** so you can verify the exact schema mapping.
   - Click **Next**.

### Step 3: Map the `'Dealt With It'` MS List Schema to Dataverse Columns

On the **Configure table and column names** screen, configure the **Table properties** and verify the **13 column mappings** (plus the SharePoint Primary Key `ID`):

#### Table Properties
- **Display Name**: `Dealt With It Incident`
- **Plural Name**: `Dealt With It Incidents`
- **Schema Name**: `DealtWithItIncident` *(Dataverse prefixes this with your publisher prefix, e.g. `cr8a1_DealtWithItIncident`)*
- **Primary Field**: `Title`
- **External Primary Key**: `ID` *(SharePoint's built-in integer item ID)*

#### Column Mapping Table (MS List ↔ Dataverse Virtual Table)

| External Column (MS List) | External Type | Dataverse Display Name | Dataverse Schema Name (after prefix `crXXX_`) | Dataverse Data Type |
| :--- | :--- | :--- | :--- | :--- |
| `ID` *(Built-in PK)* | Integer | `External ID` | `crXXX_id` | Whole Number / Primary Key |
| `Title` | String | `Title` | `crXXX_title` | Single line of text (Primary Name) |
| `Telegram Sender` | String | `Telegram Sender` | `crXXX_telegramsender` | Single line of text |
| `Full Transcript` | MultilineText | `Full Transcript` | `crXXX_fulltranscript` | Multiple lines of text |
| `Who` | String | `Who` | `crXXX_who` | Single line of text |
| `Where` | String | `Where` | `crXXX_where` | Single line of text |
| `What` | MultilineText | `What` | `crXXX_what` | Multiple lines of text |
| `When` | String | `When` | `crXXX_when` | Single line of text |
| `Action Taken` | MultilineText | `Action Taken` | `crXXX_actiontaken` | Multiple lines of text |
| `Further Action Required` | Boolean | `Further Action Required` | `crXXX_furtheractionrequired` | Yes/No (Two Options) |
| `Further Action` | MultilineText | `Further Action` | `crXXX_furtheraction` | Multiple lines of text |
| `Reporter Email` | String | `Reporter Email` | `crXXX_reporteremail` | Single line of text |
| `Team` | String | `Team` | `crXXX_team` | Single line of text |
| `AI Processed` | Boolean | `AI Processed` | `crXXX_aiprocessed` | Yes/No (Two Options) |

Click **Next** → review the summary → click **Finish**. Dataverse will generate the Virtual Table in ~15–30 seconds.

---

### Step 4: Connect the Dataverse Virtual Table in Power Apps Studio

1. Open your **`Dealt with it`** Canvas App in **Power Apps Studio** (`https://make.powerapps.com`).
2. Click **Data** (cylinder icon on the left sidebar) → **+ Add data**.
3. Under **Current environment (Dataverse)**, search for and select **`Dealt With It Incidents`** (your new Virtual Table).
4. **Important Note on Photo Attachments with Virtual Tables**:
   - Dataverse Virtual Tables for SharePoint do **not** expose the built-in SharePoint `Attachments` binary stream column directly through the Virtual Table provider.
   - **Best-Practice Hybrid Binding**: If your workers attach photos from `frmPhotoAttachments`, also add the direct **SharePoint Connector** (`'Dealt With It'`) in the **Data** panel solely for the `frmPhotoAttachments` control, or use the direct SharePoint connector for both text and photos (see **Path B** below).

#### Power Fx Formulas When Using the Dataverse Virtual Table (`'Dealt With It Incidents'`)

In Power Fx, Dataverse allows you to reference columns by their **Display Name** (identical to your MS List column names!). For `Yes/No` columns in Dataverse, Dataverse uses an OptionSet (`'Further Action Required (Dealt With It Incidents)'.Yes` / `.No`):

```powerfx
// Submit Report Button (OnSelect) — Dataverse Virtual Table Version
Set(varGeneratedTitle, Text(Now(), "yyyymmdd-hhmm") & "-" & Text(RandBetween(1000, 9999)));

Patch(
    'Dealt With It Incidents',
    Defaults('Dealt With It Incidents'),
    {
        Title: varGeneratedTitle,
        'Telegram Sender': User().FullName,
        'Full Transcript': txtVoiceTranscript.Text,
        'Reporter Email': Lower(User().Email),
        Team: varUserTeam,
        'AI Processed': 'AI Processed (Dealt With It Incidents)'.No
    }
);
Notify("Report written through Dataverse to MS List! AI Hub is analyzing 4W-A+F.", NotificationType.Success);
```

---

## Part 3: Path B — Direct SharePoint Standard Connector + Dataverse AI Hub (Recommended for M365 Education)

If you are deploying on a **standard Microsoft 365 Education (A1/A3/A5) licence**, connecting your Power Apps Canvas App **directly to the SharePoint connector** while letting **Power Automate call the Dataverse AI Hub prompt** is the recommended architecture because:
1. It requires **zero Premium Power Apps licences** for staff/students submitting reports.
2. It supports **native SharePoint Photo Attachments** (`frmPhotoAttachments.Updates`) in the exact same `Patch()` call.
3. Every column in `/powerapps/DealtWithIt_CanvasApp.pa.yaml` is already pre-written for this exact connector.

### Step 1: Add the SharePoint Data Sources in Power Apps Studio

1. Open **Power Apps Studio** → click **Data** (left sidebar) → **+ Add data**.
2. Search for **SharePoint** and select the **SharePoint** connector.
3. Choose your SharePoint Site URL and check your 3 Microsoft Lists:
   - **`Dealt With It`** *(Main 4W-A+F Incident List)*
   - **`Dealt_With_It_Users`** *(RBAC Role & Team Directory)*
   - **`Dealt_With_It_OrgConfig`** *(Dynamic Branding & Settings)*
4. Click **Connect**.

### Step 2: Verify Complete Two-Way Sync Between Power Apps UI, MS List, and AI Hub

Here is how data flows seamlessly in both directions between the Power Apps UI and your **`Dealt With It`** Microsoft List:

```text
[Power Apps UI: Submit Report]
       │
       │ 1. Patch('Dealt With It', Defaults('Dealt With It'), frmPhotoAttachments.Updates, {...})
       ▼
[Microsoft List: 'Dealt With It']
  • Title: "20260907-0932-2076"
  • Telegram Sender: "Sarah Jenkins"
  • Full Transcript: "Hi, it's Sarah here. Just reporting..."
  • Attachments: [incident_photo.jpg]
  • AI Processed: No (false)
       │
       │ 2. Triggers Power Automate ("When an item is created" where AI_x0020_Processed != true)
       ▼
[Dataverse / AI Hub Prompt: 'DealtWithIt_4WAF_Extractor']
  • Extracts JSON: { who, where, what, when, actionTaken, furtherActionRequired, furtherAction }
       │
       │ 3. Power Automate "Update item" writes 4W-A+F back to the same MS List row
       │    and sets AI Processed = Yes (true)
       ▼
[Power Apps UI: Reports Hub (scrReportsHub)]
  • Refresh('Dealt With It') pulls the updated row
  • Displays green "✅ 4W-A+F Analyzed by AI Hub" badge + structured 4W-A+F card
```

### Step 3: Exact Column-by-Column Mapping Reference (Power Apps UI ↔ MS List ↔ Power Automate)

Use this lookup table whenever you edit a control in Power Apps or an expression in Power Automate:

| Power Apps UI Control | Power Fx Field in `Patch()` / `ThisItem` | MS List Column Display Name | Power Automate Dynamic Expression (`triggerOutputs()`) |
| :--- | :--- | :--- | :--- |
| Auto-generated on Submit | `Title` | **`Title`** | `@{triggerOutputs()?['body/Title']}` |
| Signed-in `User().FullName` | `'Telegram Sender'` | **`Telegram Sender`** | `@{triggerOutputs()?['body/Telegram_x0020_Sender']}` |
| `txtVoiceTranscript.Text` | `'Full Transcript'` | **`Full Transcript`** | `@{triggerOutputs()?['body/Full_x0020_Transcript']}` |
| `frmPhotoAttachments` | `frmPhotoAttachments.Updates` | **`Attachments`** *(Built-in)* | `@{triggerOutputs()?['body/{HasAttachments}']}` |
| `lblCardWho` | `ThisItem.Who` | **`Who`** | Updated via `@{body('Parse_JSON')?['who']}` |
| `lblCardWhere` | `ThisItem.Where` | **`Where`** | Updated via `@{body('Parse_JSON')?['where']}` |
| `lblCardWhat` | `ThisItem.What` | **`What`** | Updated via `@{body('Parse_JSON')?['what']}` |
| `lblCardWhen` | `ThisItem.When` | **`When`** | Updated via `@{body('Parse_JSON')?['when']}` |
| `lblCardAction` | `ThisItem.'Action Taken'` | **`Action Taken`** | Updated via `@{body('Parse_JSON')?['actionTaken']}` |
| `lblCardFurtherAction` (Visibility) | `ThisItem.'Further Action Required'` | **`Further Action Required`** | Updated via `@{body('Parse_JSON')?['furtherActionRequired']}` |
| `lblCardFurtherAction` (Text) | `ThisItem.'Further Action'` | **`Further Action`** | Updated via `@{body('Parse_JSON')?['furtherAction']}` |
| Signed-in `Lower(User().Email)` | `'Reporter Email'` | **`Reporter Email`** | `@{triggerOutputs()?['body/Reporter_x0020_Email']}` |
| Looked-up `varUserTeam` | `Team` | **`Team`** | `@{triggerOutputs()?['body/Team']}` |
| `lblAIProcessingStatus` | `ThisItem.'AI Processed'` | **`AI Processed`** | Updated to `true` (`Yes`) after AI Hub finishes |

---

## Part 4: Ensuring Real-Time Sync & Preventing Delegation Warnings in Power Apps

To guarantee seamless synchronization as your **`Dealt With It`** list grows beyond 500–2,000 rows:

1. **Increase the Data Row Limit in Power Apps Studio**:
   - Go to **Settings** (top bar in Power Apps Studio) → **General** → scroll to **Data row limit** and change it from `500` to **`2000`** (the maximum allowed).
2. **Index the Filter Columns in Microsoft Lists**:
   - In your **`Dealt With It`** Microsoft List, click the **Gear icon (⚙️)** → **List settings** → scroll down to **Indexed columns** → click **Create a new index**:
     - Index 1: **`Reporter Email`**
     - Index 2: **`Team`**
     - Index 3: **`AI Processed`**
     - Index 4: **`Created`**
   - Indexing these 4 columns ensures SharePoint and Dataverse execute RBAC queries (`MY_REPORTS`, `TEAM_REPORTS`) server-side without throttling.
3. **Auto-Refresh When Navigating to the Reports Hub**:
   - On `scrReportsHub`, set the screen's **`OnVisible`** property to:
     ```powerfx
     If(Connection.Connected, Refresh('Dealt With It'))
     ```
   - This ensures that as soon as a worker submits a report and switches to the **Reports Hub** tab (or taps the **↻ Refresh from MS List** button), Power Apps fetches the newly populated **4W-A+F** fields written by the AI Hub Power Automate flow.
