import type { IncidentRecord, OrgConfig, UserPermission } from '../types';

const DB_NAME = 'dealt_with_it_pwa_db';
const DB_VERSION = 1;

const STORES = {
  INCIDENTS: 'incidents',
  ORGS: 'org_configs',
  USERS: 'user_permissions',
} as const;

function openDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, DB_VERSION);

    request.onupgradeneeded = () => {
      const db = request.result;
      if (!db.objectStoreNames.contains(STORES.INCIDENTS)) {
        const store = db.createObjectStore(STORES.INCIDENTS, { keyPath: 'id' });
        store.createIndex('orgId', 'orgId', { unique: false });
        store.createIndex('syncStatus', 'syncStatus', { unique: false });
      }
      if (!db.objectStoreNames.contains(STORES.ORGS)) {
        db.createObjectStore(STORES.ORGS, { keyPath: 'orgId' });
      }
      if (!db.objectStoreNames.contains(STORES.USERS)) {
        const store = db.createObjectStore(STORES.USERS, { keyPath: 'userId' });
        store.createIndex('orgId', 'orgId', { unique: false });
      }
    };

    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}

function getAllFromStore<T>(db: IDBDatabase, storeName: string): Promise<T[]> {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(storeName, 'readonly');
    const store = tx.objectStore(storeName);
    const req = store.getAll();
    req.onsuccess = () => resolve(req.result as T[]);
    req.onerror = () => reject(req.error);
  });
}

function putItem<T>(db: IDBDatabase, storeName: string, item: T): Promise<void> {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(storeName, 'readwrite');
    tx.objectStore(storeName).put(item);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

function putMany<T>(db: IDBDatabase, storeName: string, items: T[]): Promise<void> {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(storeName, 'readwrite');
    const store = tx.objectStore(storeName);
    items.forEach((item) => store.put(item));
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

function deleteItem(db: IDBDatabase, storeName: string, key: string): Promise<void> {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(storeName, 'readwrite');
    tx.objectStore(storeName).delete(key);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

export function getSeedData(): {
  orgs: OrgConfig[];
  users: UserPermission[];
  incidents: IncidentRecord[];
} {
  const now = Date.now();

  const orgs: OrgConfig[] = [
    {
      orgId: 'org-metro',
      orgName: 'College Health & Safety',
      tagline: 'Proactive Safety · Dealt With It',
      brandColorHex: '#5B5FC7',
      sharePointSiteUrl: 'https://college.sharepoint.com/sites/HealthAndSafety',
      msListName: 'Dealt With It',
      tenantId: 'college-365-tenant-id',
      clientId: 'dealt-with-it-teams-pwa',
      teamsChannelName: 'Health & Safety Alerts',
      teamsWebhookOrGraph: '',
      isActive: true,
    },
    {
      orgId: 'org-apex',
      orgName: 'Estates & Facilities Ops',
      tagline: 'Zero Harm Every Shift',
      brandColorHex: '#EA580C',
      sharePointSiteUrl: 'https://college.sharepoint.com/sites/Estates',
      msListName: 'Dealt With It',
      tenantId: 'estates-tenant-id',
      clientId: 'estates-teams-pwa-client',
      teamsChannelName: 'Estates Incident Response',
      teamsWebhookOrGraph: '',
      isActive: false,
    },
  ];

  const users: UserPermission[] = [
    {
      userId: 'darren.hankey@college.ac.uk',
      userName: 'Darren Hankey',
      accessLevel: 'College',
      appRole: 'Admin',
      isActive: true,
      assignedTeam: 'School of Science & Estates',
      orgId: 'org-metro',
      department: 'College Executive & HSE Admin',
      msListRecordId: 'USR-101',
      deletedFromMsInstance: false,
    },
    {
      userId: 'sue.baker@college.ac.uk',
      userName: 'Sue Baker',
      accessLevel: 'School',
      appRole: 'Reporter',
      isActive: true,
      assignedTeam: 'School of Science & Estates',
      orgId: 'org-metro',
      department: 'School Operations Lead',
      msListRecordId: 'USR-102',
      deletedFromMsInstance: false,
    },
    {
      userId: 'sarah.jenkins@college.ac.uk',
      userName: 'Sarah Jenkins',
      accessLevel: 'Reporter',
      appRole: 'Reporter',
      isActive: true,
      assignedTeam: 'School of Science & Estates',
      orgId: 'org-metro',
      department: 'Science Department',
      msListRecordId: 'USR-103',
      deletedFromMsInstance: false,
    },
    {
      userId: 'marcus.vance@college.ac.uk',
      userName: 'Marcus Vance',
      accessLevel: 'School',
      appRole: 'Reporter',
      isActive: true,
      assignedTeam: 'School of Engineering',
      orgId: 'org-metro',
      department: 'Engineering & Workshops',
      msListRecordId: 'USR-104',
      deletedFromMsInstance: false,
    },
    {
      userId: 'tom.bradley@college.ac.uk',
      userName: 'Tom Bradley',
      accessLevel: 'Reporter',
      appRole: 'Reporter',
      isActive: false,
      assignedTeam: 'School of Science & Estates',
      orgId: 'org-metro',
      department: 'Estates & Maintenance (Removed from MS Instance)',
      msListRecordId: 'USR-105',
      deletedFromMsInstance: true,
    },
  ];

  const incidents: IncidentRecord[] = [
    {
      id: 'inc-seed-2076',
      orgId: 'org-metro',
      reporterId: 'sarah.jenkins@college.ac.uk',
      reporterName: 'Sarah Jenkins',
      teamId: 'School of Science & Estates',
      who: 'Sarah Jenkins (Science Department)',
      what: 'A large bottle of water was spilled, creating a slip hazard.',
      whereLocation: 'Main reception area, near the lift',
      whenTime: 'Ten minutes ago',
      actionTaken: 'Placed a wet floor sign and cordoned off the area.',
      furtherActionRequired: true,
      furtherActionDescription:
        'Cleaning/Estates team to mop and dry the cordoned reception floor area and remove wet floor signs once dry.',
      furtherActionOwner: 'Estates & Cleaning',
      furtherActionPriority: 'MEDIUM',
      remediationStatus: 'Partially Remediated',
      riskLevel: 'Medium',
      photoDataUrls: [],
      rawVoiceTranscript:
        "Hi, this is Sarah Jenkins from the science department. I'm reporting a slip hazard in the main reception area, near the lift. A student spilled a large bottle of water about ten minutes ago. I've placed a wet floor sign and cordoned off the area.",
      syncStatus: 'SYNCED',
      msListItemId: '20260907-0932-2076',
      teamsMessageId: 'TM-2076',
      aiProcessed: true,
      createdAt: now - 3600_000 * 2,
      syncedAt: now - 3600_000 * 2,
    },
    {
      id: 'inc-seed-5119',
      orgId: 'org-metro',
      reporterId: 'darren.hankey@college.ac.uk',
      reporterName: 'Darren Hankey',
      teamId: 'School of Science & Estates',
      who: 'Darren Hankey and Sue Baker',
      what: 'Blocked fire exits',
      whereLocation: 'Food court and Cafe Repro',
      whenTime: 'Wednesday 2nd September',
      actionTaken: 'The fire exits were unblocked immediately on walk-around.',
      furtherActionRequired: false,
      furtherActionDescription:
        'None required; both fire exits in the food court and Cafe Repro were cleared on site.',
      furtherActionOwner: 'Completed on site',
      furtherActionPriority: 'LOW',
      remediationStatus: 'Fully Remediated',
      riskLevel: 'Medium',
      photoDataUrls: [],
      rawVoiceTranscript:
        'Last week on Wednesday the 2nd of September, myself and Sue Baker did a walk-around, we had two dealt with it. Two fire exits in the food court and in Cafe Repro had sort of slightly blocked, so we unblocked them.',
      syncStatus: 'SYNCED',
      msListItemId: '20260907-0935-5119',
      teamsMessageId: 'TM-5119',
      aiProcessed: true,
      createdAt: now - 3600_000 * 18,
      syncedAt: now - 3600_000 * 18,
    },
  ];

  return { orgs, users, incidents };
}

export const dbStore = {
  async initAndLoad(): Promise<{
    orgs: OrgConfig[];
    users: UserPermission[];
    incidents: IncidentRecord[];
  }> {
    const db = await openDb();
    let orgs = await getAllFromStore<OrgConfig>(db, STORES.ORGS);
    let users = await getAllFromStore<UserPermission>(db, STORES.USERS);
    let incidents = await getAllFromStore<IncidentRecord>(db, STORES.INCIDENTS);

    if (orgs.length === 0) {
      const seed = getSeedData();
      await putMany(db, STORES.ORGS, seed.orgs);
      await putMany(db, STORES.USERS, seed.users);
      await putMany(db, STORES.INCIDENTS, seed.incidents);
      orgs = seed.orgs;
      users = seed.users;
      incidents = seed.incidents;
    }

    incidents.sort((a, b) => b.createdAt - a.createdAt);
    users.sort((a, b) => a.userName.localeCompare(b.userName));
    return { orgs, users, incidents };
  },

  async saveIncident(incident: IncidentRecord): Promise<void> {
    const db = await openDb();
    await putItem(db, STORES.INCIDENTS, incident);
  },

  async deleteIncident(id: string): Promise<void> {
    const db = await openDb();
    await deleteItem(db, STORES.INCIDENTS, id);
  },

  async saveOrg(org: OrgConfig): Promise<void> {
    const db = await openDb();
    await putItem(db, STORES.ORGS, org);
  },

  async saveOrgs(orgs: OrgConfig[]): Promise<void> {
    const db = await openDb();
    await putMany(db, STORES.ORGS, orgs);
  },

  async saveUser(user: UserPermission): Promise<void> {
    const db = await openDb();
    await putItem(db, STORES.USERS, user);
  },

  async saveUsers(users: UserPermission[]): Promise<void> {
    const db = await openDb();
    await putMany(db, STORES.USERS, users);
  },
};
