# 'Dealt with it' — Power Automate & AI Hub Setup Guide (Matched to Your MS List Export)

This guide is aligned directly with your existing **`Dealt With It`** Microsoft List export (`Dealt_With_It_0fdc57b9.csv`).

---

## Step 1: Your Existing Microsoft List + 5 New Columns to Add

Your existing **`Dealt With It`** list already has these 8 columns:
1. **`Title`** *(Single line of text — e.g. `20260907-0932-2076`)*
2. **`Telegram Sender`** *(Single line of text — now populated with the submitter's name & department, e.g. `Sarah Jenkins (Science Department)`)*
3. **`Full Transcript`** *(Multiple lines of text — the raw voice note transcript)*
4. **`Who`** *(Single line of text)*
5. **`Where`** *(Single line of text)*
6. **`What`** *(Multiple lines of text)*
7. **`When`** *(Single line of text)*
8. **`Action Taken`** *(Multiple lines of text)*

### Add These 5 New Columns to Your Existing `Dealt With It` List:
Click **+ Add column** in your existing list and add:

| Column Name | Column Type | Default / Settings | Purpose |
| :--- | :--- | :--- | :--- |
| **`Further Action Required`** | **Yes/No** | Default: **No** | Flags whether follow-up action is needed |
| **`Further Action`** | **Multiple lines of text** | Plain text | Describes what further action should be taken |
| **`Reporter Email`** | **Single line of text** | — | Stores `Lower(User().Email)` for "My Reports" filtering |
| **`Team`** | **Single line of text** | — | Stores department/team (e.g., `Science Department`) for "Team Reports" |
| **`AI Processed`** | **Yes/No** | Default: **No** | Prevents the Power Automate flow from re-triggering after updating the row |

---

## Step 2: Create the AI Hub Agent Prompt (`DealtWithIt_4WAF_Extractor`)

1. Go to **Power Automate** (`https://make.powerautomate.com`).
2. Click **AI hub** → **Prompts** → **Create text with GPT using a prompt**.
3. Name the prompt: **`DealtWithIt_4WAF_Extractor`**
4. In **Prompt settings**:
   - Add **2 Input Variables**:
     - `FullTranscript` *(Sample value: "Hi, this is Sarah Jenkins from the science department. I'm reporting a slip hazard in the main reception area, near the lift. A student spilled a large bottle of water about ten minutes ago. I've placed a wet floor sign and cordoned off the area.")*
     - `Sender` *(Sample value: "Sarah Jenkins (Science Department)")*
   - Set **Output** format to **JSON**.
5. Paste the following prompt into the editor (replacing `{{FullTranscript}}` and `{{Sender}}` with the dynamic input pills via **+ Insert**):

```text
You are a Health & Safety AI assistant processing a "Dealt with it" voice report—a hazard or near-miss that a staff member spotted and immediately remediated on site.

Analyze the transcript below and extract the 4W-A fields (Who, Where, What, When, Action Taken) plus determine whether Further Action is required.

Submitter / Sender: {{Sender}}
Full Voice Transcript: {{FullTranscript}}

Extraction Rules:
1. "Who": Who spotted and dealt with the hazard (e.g., "Sarah Jenkins" or "The speaker and Sue Baker"). If not stated in the transcript, use {{Sender}}.
2. "Where": The specific area, room, or location mentioned (e.g., "Main reception area, near the lift" or "Food court and Cafe Repro").
3. "What": Concise description of the hazard or near-miss condition (e.g., "A large bottle of water was spilled, creating a slip hazard." or "Blocked fire exits").
4. "When": When the incident occurred as stated in the transcript (e.g., "Ten minutes ago" or "Wednesday 2nd September").
5. "ActionTaken": What immediate action was taken to deal with it (e.g., "Placed a wet floor sign and cordoned off the area." or "The fire exits were unblocked").
6. "FurtherActionRequired": Boolean (true or false). Set to true if the remediation was only temporary (e.g., cordoning off a spill or electrical fault that still needs cleaning, repair, or estates follow-up). Set to false if the hazard was completely resolved (e.g., unblocking a fire exit or picking up debris).
7. "FurtherAction": If FurtherActionRequired is true, state what further action should be taken and by whom (e.g., "Estates/Cleaning team to mop and dry the cordoned reception floor area"). If false, state "None required - fully resolved on the spot".

Return ONLY a valid JSON object matching this exact structure:
{
  "Who": "Sarah Jenkins",
  "Where": "Main reception area, near the lift",
  "What": "A large bottle of water was spilled, creating a slip hazard.",
  "When": "Ten minutes ago",
  "ActionTaken": "Placed a wet floor sign and cordoned off the area.",
  "FurtherActionRequired": true,
  "FurtherAction": "Cleaning/Estates team to mop up spilled water and remove cordon once dry."
}
```

6. Click **Test prompt** to verify the JSON output, then click **Save custom prompt**.

---

## Step 3: Build the Power Automate Cloud Flow

1. In Power Automate, click **Create** → **Automated cloud flow**.
2. **Flow name**: `Dealt With It - AI Hub 4W-A+F Processor`
3. **Trigger**: **When an item is created (SharePoint)**.

### Action 1: Trigger — *When an item is created (SharePoint)*
- **Site Address**: Select your SharePoint site.
- **List Name**: Select **`Dealt With It`**.
- **Settings (`...` → Settings → Trigger Conditions)**: Add this condition so the flow only triggers on unprocessed items:
  ```text
  @not(equals(triggerOutputs()?['body/AI_x0020_Processed'], true))
  ```

### Action 2: AI Builder — *Create text with GPT using a prompt*
- **Prompt**: `DealtWithIt_4WAF_Extractor`
- **FullTranscript**: Select **`Full Transcript`** from the SharePoint trigger (`@{triggerOutputs()?['body/Full_x0020_Transcript']}`)
- **Sender**: Select **`Telegram Sender`** from the SharePoint trigger (`@{triggerOutputs()?['body/Telegram_x0020_Sender']}`)

### Action 3: Data Operation — *Parse JSON*
- **Content**: Select **`Text`** from the *Create text with GPT using a prompt* step (`@{outputs('Create_text_with_GPT_using_a_prompt')?['body/responsev2/predictionOutput/text']}`)
- **Schema**:
```json
{
  "type": "object",
  "properties": {
    "Who": { "type": "string" },
    "Where": { "type": "string" },
    "What": { "type": "string" },
    "When": { "type": "string" },
    "ActionTaken": { "type": "string" },
    "FurtherActionRequired": { "type": "boolean" },
    "FurtherAction": { "type": "string" }
  }
}
```

### Action 4: SharePoint — *Update item*
- **Site Address**: Your SharePoint Site
- **List Name**: **`Dealt With It`**
- **Id**: Select **`ID`** from *When an item is created* (`@{triggerOutputs()?['body/ID']}`)
- **Title**: Select **`Title`** from *When an item is created* (`@{triggerOutputs()?['body/Title']}`)
- **Who**: `@{body('Parse_JSON')?['Who']}`
- **Where**: `@{body('Parse_JSON')?['Where']}`
- **What**: `@{body('Parse_JSON')?['What']}`
- **When**: `@{body('Parse_JSON')?['When']}`
- **Action Taken**: `@{body('Parse_JSON')?['ActionTaken']}`
- **Further Action Required**: `@{body('Parse_JSON')?['FurtherActionRequired']}`
- **Further Action**: `@{body('Parse_JSON')?['FurtherAction']}`
- **AI Processed**: `Yes` (`true`)
