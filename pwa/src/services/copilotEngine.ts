import type { CopilotExtractionResult, FurtherActionPriority, RemediationStatus, RiskLevel } from '../types';

export async function analyzeIncident4WAF(
  voiceTranscript: String,
  manualNotes = ''
): Promise<CopilotExtractionResult> {
  await new Promise((r) => setTimeout(r, 650));

  const combinedInput = `${voiceTranscript} ${manualNotes}`.trim();
  if (!combinedInput) {
    return {
      who: 'Field Operator',
      what: 'Potential trip hazard identified during safety walkthrough',
      whereLocation: 'Site Operations Area',
      whenTime: 'During current shift',
      actionTaken: 'Secured immediate perimeter and alerted nearby team members',
      furtherActionRequired: true,
      furtherActionDescription: 'Inspect area during next scheduled safety sweep',
      furtherActionOwner: 'Facilities & Safety',
      furtherActionPriority: 'MEDIUM',
      remediationStatus: 'Partially Remediated',
      riskLevel: 'Medium',
      detectedHazards: ['Workplace Safety'],
    };
  }

  const lower = combinedInput.toLowerCase();

  const who = lower.includes('sarah jenkins')
    ? 'Sarah Jenkins'
    : lower.includes('sue baker')
      ? 'The speaker and Sue Baker'
      : lower.includes('darren')
        ? 'Darren Hankey'
        : lower.includes('marcus')
          ? 'Marcus Vance (Engineering)'
          : lower.includes('priya')
            ? 'Priya Patel (Student Services)'
            : lower.includes('crew') || lower.includes('team')
              ? 'Field Maintenance Crew'
              : lower.includes('contractor')
                ? 'External Electrical Contractor'
                : 'On-Duty Staff Member';

  const what =
    lower.includes('bottle of water') || (lower.includes('slip') && lower.includes('reception'))
      ? 'A large bottle of water was spilled, creating a slip hazard.'
      : lower.includes('fire exit') && (lower.includes('cafe repro') || lower.includes('food court'))
        ? 'Blocked fire exits'
        : lower.includes('oil') || lower.includes('spill') || lower.includes('leak')
          ? 'Liquid spill creating a slippery walking surface near access route'
          : lower.includes('cable') || lower.includes('wire') || lower.includes('conduit')
            ? 'Damaged conduit or trailing cable creating electrical/trip hazard'
            : lower.includes('guard') || lower.includes('machine')
              ? 'Safety interlock guard misaligned on workshop machinery'
              : lower.includes('ladder') || lower.includes('scaffold')
                ? 'Unsecured stepladder left upright near access bay'
                : lower.includes('trip') || lower.includes('banding')
                  ? 'Loose packaging strap / banding caught on floor walkway'
                  : combinedInput.slice(0, 140);

  const whereLocation =
    lower.includes('reception') && lower.includes('lift')
      ? 'Main reception area, near the lift'
      : lower.includes('food court') || lower.includes('cafe repro')
        ? 'Food court and Cafe Repro'
        : lower.includes('corridor') || lower.includes('block b')
          ? 'Block B Ground Floor Corridor'
          : lower.includes('warehouse')
            ? 'Warehouse 2 - Transit Bay'
            : lower.includes('workshop') || lower.includes('bay')
              ? 'Main Workshop - Machine Bay 3'
              : lower.includes('stair') || lower.includes('exit')
                ? 'South Stairwell & Emergency Exit'
                : 'Campus / Operations Area';

  const whenTime = lower.includes('ten minutes ago')
    ? 'Ten minutes ago'
    : lower.includes('wednesday') && lower.includes('september')
      ? 'Wednesday 2nd September'
      : lower.includes('morning') || lower.includes('am')
        ? 'Morning Shift (~08:45 AM)'
        : lower.includes('afternoon') || lower.includes('pm')
          ? 'Afternoon Shift (~14:20 PM)'
          : lower.includes('night')
            ? 'Night Shift Patrol'
            : 'Just now during walkthrough';

  const actionTaken = lower.includes('wet floor sign')
    ? 'Placed a wet floor sign and cordoned off the area.'
    : lower.includes('fire exit') && lower.includes('unblock')
      ? 'The fire exits were unblocked immediately.'
      : lower.includes('oil') || lower.includes('spill')
        ? 'Applied absorbent granules, placed hazard cone, and cordoned area.'
        : lower.includes('cable') || lower.includes('wire')
          ? 'Isolated hazard, taped or routed cable safely, and flagged with warning tag.'
          : lower.includes('guard')
            ? 'Stopped machinery and secured protective interlock guard before restarting.'
            : lower.includes('banding') || lower.includes('trip')
              ? 'Removed loose obstacle, disposed safely, and swept walkway clear.'
              : 'Intervened immediately, removed direct obstacle, and made area safe.';

  const requiresFurtherAction =
    lower.includes('cordoned') ||
    lower.includes('wet floor') ||
    lower.includes('cable') ||
    lower.includes('leak') ||
    lower.includes('repair') ||
    lower.includes('replace') ||
    lower.includes('temporary') ||
    lower.includes('further') ||
    lower.includes('order');

  let furtherActionDescription: string;
  let furtherActionOwner: string;
  let furtherActionPriority: FurtherActionPriority;
  let remediationStatus: RemediationStatus;

  if (requiresFurtherAction) {
    furtherActionDescription =
      lower.includes('bottle of water') || lower.includes('wet floor')
        ? 'Estates/Cleaning team to mop and dry the cordoned reception floor area and remove wet floor signs once dry.'
        : lower.includes('cable') || lower.includes('wire')
          ? 'Permanent rewiring or conduit inspection required by Estates Electrical team.'
          : lower.includes('oil') || lower.includes('leak')
            ? 'Inspect pump seals and replace worn gasket before resuming normal operation.'
            : 'Perform formal technical follow-up inspection and log facilities work order.';

    furtherActionOwner =
      lower.includes('bottle of water') || lower.includes('wet floor')
        ? 'Estates & Cleaning'
        : lower.includes('cable') || lower.includes('wire')
          ? 'Electrical Maintenance'
          : lower.includes('oil') || lower.includes('leak')
            ? 'Mechanical & Hydraulics Team'
            : 'Facilities & Estates';

    furtherActionPriority =
      lower.includes('high') || lower.includes('severe') || lower.includes('voltage')
        ? 'HIGH'
        : 'MEDIUM';
    remediationStatus = 'Partially Remediated';
  } else {
    furtherActionDescription = 'None required; risk eliminated and confirmed by on-site remediation.';
    furtherActionOwner = 'Completed on site';
    furtherActionPriority = 'LOW';
    remediationStatus = 'Fully Remediated';
  }

  const riskLevel: RiskLevel =
    furtherActionPriority === 'HIGH' || lower.includes('high') || lower.includes('danger')
      ? 'High'
      : lower.includes('minor') || lower.includes('low')
        ? 'Low'
        : 'Medium';

  const detectedHazards: string[] = [];
  if (lower.includes('spill') || lower.includes('oil') || lower.includes('water') || lower.includes('slip')) {
    detectedHazards.push('Slip/Trip');
  }
  if (lower.includes('wire') || lower.includes('cable')) detectedHazards.push('Electrical');
  if (lower.includes('fire') || lower.includes('exit')) detectedHazards.push('Fire Safety');
  if (lower.includes('guard') || lower.includes('machine')) detectedHazards.push('Mechanical');
  if (detectedHazards.length === 0) detectedHazards.push('Workplace Safety');

  return {
    who,
    what,
    whereLocation,
    whenTime,
    actionTaken,
    furtherActionRequired: requiresFurtherAction,
    furtherActionDescription,
    furtherActionOwner,
    furtherActionPriority,
    remediationStatus,
    riskLevel,
    detectedHazards,
  };
}
