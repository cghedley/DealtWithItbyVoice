# Microsoft List Schema Changes (`Dealt With It`)

This document specifies the exact schema of your existing **`Dealt With It`** Microsoft List (based on your exported `Dealt With It.csv`) and the **5 new columns** to add so it supports the full **4W-A+F model** (*+Further Action*), **Power Automate AI Hub loop prevention**, and **3-tier Role-Based Access Control (RBAC)** in Power Apps.

---

## 1. Existing Columns in `Dealt With It` (Keep Unchanged)

Your current Microsoft List already has these **8 columns**, which the Power App (`DealtWithIt_CanvasApp.pa.yaml`) and Power Automate flow (`power_automate_flow_template.json`) are pre-configured to use directly:

| Display Name in MS List | SharePoint Internal Name (Power Automate) | Power Fx Name (Power Apps) | Column Type | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| **`Title`** | `Title` | `Title` | Single line of text | Timestamp ID (`YYYYMMDD-HHMM-xxxx`, e.g., `20260907-0932-2076`) |
| **`Telegram Sender`** | `Telegram_x0020_Sender` | `'Telegram Sender'` | Single line of text | Reporter's Display Name (`User().FullName` or Telegram sender) |
| **`Full Transcript`** | `Full_x0020_Transcript` | `'Full Transcript'` | Multiple lines of text | Raw voice transcript dictated or submitted by the reporter |
| **`Who`** | `Who` | `Who` | Single line of text | **4W-A+F**: Person(s) involved (extracted by AI Hub) |
| **`Where`** | `Where` | `Where` | Single line of text | **4W-A+F**: Specific location (extracted by AI Hub) |
| **`What`** | `What` | `What` | Multiple lines of text | **4W-A+F**: Hazard / near-miss description (extracted by AI Hub) |
| **`When`** | `When` | `When` | Single line of text | **4W-A+F**: Time of occurrence (extracted by AI Hub) |
| **`Action Taken`** | `Action_x0020_Taken` | `'Action Taken'` | Multiple lines of text | **4W-A+F**: Immediate remediation taken (extracted by AI Hub) |
| *(Attachments)* | `Attachments` | `Attachments` | Built-in Attachments | Stores photos taken or attached in Power Apps |

---

## 2. The 5 New Columns to Add to `Dealt With It`

In **Microsoft Lists**, open your **`Dealt With It`** list, click **+ Add column** at the far right of the header row, and add these **5 columns**:

| # | Column Display Name | Column Type | Default Value | SharePoint Internal Name | Power Fx Name | Why It Is Needed |
| :- | :--- | :--- | :--- | :--- | :--- | :--- |
| **1** | **`Further Action Required`** | **Yes/No** | `No` | `Further_x0020_Action_x0020_Required` | `'Further Action Required'` | Flags whether the hazard was only partially remediated (`true`) or completely resolved (`false`). |
| **2** | **`Further Action`** | **Multiple lines of text** | *(Blank, Plain text)* | `Further_x0020_Action` | `'Further Action'` | Stores the AI Hub's `+F` follow-up description, recommended owner, and priority. |
| **3** | **`Reporter Email`** | **Single line of text** | *(Blank)* | `Reporter_x0020_Email` | `'Reporter Email'` | Stores `Lower(User().Email)` so workers filtering by **My Reports** see their own submissions. |
| **4** | **`Team`** | **Single line of text** | *(Blank)* | `Team` | `Team` | Stores the reporter's team/department so **Team Leads** can filter by **Team Reports**. |
| **5** | **`AI Processed`** | **Yes/No** | `No` | `AI_x0020_Processed` | `'AI Processed'` | Prevents infinite loops in Power Automate (flow only triggers when `AI Processed` is `false`, then sets it to `true`). |

> **Important Note on Internal Names**:
> When creating these 5 columns in Microsoft Lists, type the exact **Column Display Name** shown above (with spaces). Alternatively, if you re-create the list from `/powerapps/lists/Dealt_With_It_Log_Template.csv`, all 13 columns (8 existing + 5 new) are created automatically in one step.

---

## 3. Companion Lists for RBAC & Dynamic Branding

Create these two small companion lists in the same SharePoint site using the CSV templates in `/powerapps/lists/`:

1. **`Dealt_With_It_Users`** (import from `/powerapps/lists/Dealt_With_It_Users_Template.csv` — automatically populated from all current users set up in the Microsoft 365 instance on first run and updated on every sync):
   - `Title` (Display Name)
   - `UserEmail` (Single line of text — Microsoft 365 email)
   - `AccessLevel` (Choice: **`Reporter`**, **`School`**, **`College`** — controls report visibility scope)
   - `UserRole` (Choice: **`Admin`**, **`Reporter`** — controls Administrator access to the **Settings** tab)
   - `Active` (Yes/No — **`Yes`** / **`No`**; only active users can submit or view reports. Users deleted from the MS instance are automatically updated to `Active = No` and are never deleted)
   - `AssignedTeam` (Single line of text — e.g., `School of Science & Estates`)
2. **`Dealt_With_It_OrgConfig`** (import from `/powerapps/lists/Dealt_With_It_OrgConfig_Template.csv`):
   - `Title` (`default`)
   - `OrgName`, `Tagline`, `BrandColorHex`, `TeamsChannelName`, `IsActive` (`Yes/No`)

---

## 4. Optional: Automated PnP PowerShell Script to Add the 5 Columns

If you have PnP PowerShell and want to add the 5 new columns to your existing `Dealt With It` list automatically instead of clicking **+ Add column** in the UI:

```powershell
# Connect to your Microsoft 365 Education SharePoint site
Connect-PnPOnline -Url "https://YOUR_TENANT.sharepoint.com/sites/YOUR_SITE" -Interactive

$ListName = "Dealt With It"

Add-PnPField -List $ListName -DisplayName "Further Action Required" -InternalName "Further_x0020_Action_x0020_Required" -Type Boolean -AddToDefaultView
Add-PnPField -List $ListName -DisplayName "Further Action" -InternalName "Further_x0020_Action" -Type Note -AddToDefaultView
Add-PnPField -List $ListName -DisplayName "Reporter Email" -InternalName "Reporter_x0020_Email" -Type Text -AddToDefaultView
Add-PnPField -List $ListName -DisplayName "Team" -InternalName "Team" -Type Text -AddToDefaultView
Add-PnPField -List $ListName -DisplayName "AI Processed" -InternalName "AI_x0020_Processed" -Type Boolean -AddToDefaultView
```
