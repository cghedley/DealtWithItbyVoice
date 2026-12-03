# Dealt with it — Proactive Safety & Hazard Remediation (MS Teams + Power Apps + AI Hub)

**Dealt with it** captures fully or partially remediated workplace hazards and near-misses using voice dictation and photographs, structures them via **AI Hub (Copilot / GPT)** into the **4W-A+F Model** (*Who, What, Where, When, Action Taken, and Further Action Required*), caches reports offline when connectivity drops, and stores all records in **Microsoft Lists** with **3-Tier Role-Based Access Control (RBAC)** inside **Microsoft Teams**.

---

## Repository Structure (GitHub Ready)

All Power Apps, Power Automate, AI Hub, Microsoft List schema guides, CSV templates, and Android prototype files are tracked and ready for GitHub sync:

| File / Directory | Purpose |
| :--- | :--- |
| **`/powerapps/lists/MS_LIST_SCHEMA_CHANGES.md`** | **Exact MS List Schema Guide** showing the **8 existing columns** from your `Dealt With It` list (`Title`, `Telegram Sender`, `Full Transcript`, `Who`, `Where`, `What`, `When`, `Action Taken`) and the **5 new columns** to add (`Further Action Required`, `Further Action`, `Reporter Email`, `Team`, `AI Processed`), plus an optional PnP PowerShell script. |
| **`/powerapps/DATAVERSE_TO_MSLIST_CONNECTOR_GUIDE.md`** | **Dataverse & SharePoint Connector Guide** detailing both **Path A (Dataverse Virtual Table via Virtual Connector Provider)** and **Path B (Direct SharePoint Standard Connector + Dataverse AI Hub)** with column-by-column schema mappings and delegation indexing. |
| **`/POWERAPPS_MIGRATION_GUIDE.md`** | **Master Deployment Guide** for updating your `Dealt With It` Microsoft List, importing the Power Apps YAML, setting up SharePoint row-level security, and publishing to Microsoft Teams. |
| **`/POWER_AUTOMATE_AND_AI_HUB_SETUP.md`** | **AI Hub Prompt & Power Automate Guide** containing the exact copy-pasteable `DealtWithIt_4WAF_Extractor` GPT prompt, Parse JSON schema, and SharePoint internal column mappings (`Full_x0020_Transcript`, `Telegram_x0020_Sender`, etc.). |
| **`/powerapps/DealtWithIt_CanvasApp.pa.yaml`** | Complete **Power Apps Canvas App YAML & Power Fx source code** (`App.OnStart`, `scrLogIncident`, `scrReportsHub`, `scrAdminSettings`) mapped to your `'Dealt With It'` list columns. |
| **`/powerapps/lists/Dealt_With_It_Log_Template.csv`** | Complete 13-column CSV template (your 8 existing columns + 5 new columns) populated with your real sample rows. |
| **`/powerapps/lists/Dealt_With_It_Users_Template.csv`** | 1-click CSV import template to create the `Dealt_With_It_Users` RBAC role & team assignment list. |
| **`/powerapps/lists/Dealt_With_It_OrgConfig_Template.csv`** | 1-click CSV import template to create the `Dealt_With_It_OrgConfig` dynamic branding list. |
| **`/power_automate_flow_template.json`** | Power Automate / Logic Apps JSON workflow definition for the SharePoint (`Dealt With It`) → AI Hub → Update Item pipeline. |
| **`/public/assets/aistudio/Dealt_With_It_0fdc57b9.csv`** | Your original exported `Dealt With It.csv` Microsoft List snapshot used as the baseline schema. |
| **`/pwa`** | **Standalone Progressive Web App (React + Vite + Tailwind + `vite-plugin-pwa`)** with offline IndexedDB queuing, Web Speech API dictation, camera photo capture, 4W-A+F structuring, 3-tier RBAC, Teams Adaptive Cards, and in-app install prompt. |
| **`/.github/workflows/deploy-pwa.yml`** | **Automated GitHub Pages deployment workflow** that builds `/pwa` with the correct repository subpath and publishes it over HTTPS. |
| **`/app/src/main/...`** | Interactive Android / Jetpack Compose reference app & live emulator preview (includes in-app Clipboard exporters under the **Admin** tab). |

---

## Deploying the PWA on GitHub Pages

1. Push this repository to GitHub (on the `main` branch).
2. In your GitHub repository, open **Settings → Pages → Build and deployment** and set **Source** to **GitHub Actions**.
3. The included workflow (`/.github/workflows/deploy-pwa.yml`) will automatically build `/pwa` and publish your installable HTTPS PWA at `https://<your-username>.github.io/<repo-name>/`.
4. To run locally: `cd pwa && npm install && npm run dev`.

---

## Quick Start Checklist (Microsoft 365 Backend)

1. **Add the 5 New Columns to Your Existing `Dealt With It` Microsoft List**:
   - Follow **`/powerapps/lists/MS_LIST_SCHEMA_CHANGES.md`** to add `Further Action Required` (Yes/No), `Further Action` (Multi-line text), `Reporter Email` (Single line text), `Team` (Single line text), and `AI Processed` (Yes/No) to your existing `Dealt With It` list.
   - Import `Dealt_With_It_Users_Template.csv` and `Dealt_With_It_OrgConfig_Template.csv` via **+ New list → From CSV**.
2. **Create the AI Hub Prompt**:
   - Open Power Automate → **AI hub** → **Prompts** → **Create text with GPT using a prompt**.
   - Paste the prompt from `POWER_AUTOMATE_AND_AI_HUB_SETUP.md` (Step 2) and set output to **JSON**.
3. **Create the Power Automate Flow**:
   - Follow Step 3 of `POWER_AUTOMATE_AND_AI_HUB_SETUP.md` (*When an item is created* on `Dealt With It` → *Run AI Hub Prompt* → *Parse JSON* → *Update item* → *Grant access to Team Lead*).
4. **Build & Publish the Power App to Microsoft Teams**:
   - Open `make.powerapps.com`, connect your SharePoint lists (`Dealt With It`, `Dealt_With_It_Users`, `Dealt_With_It_OrgConfig`), paste the formulas/YAML from `/powerapps/DealtWithIt_CanvasApp.pa.yaml`, and click **Publish → Publish to Teams**.
