import re
from collections import defaultdict
import uuid

text = """06:45 – 07:15 Wake Up + Sunlight
07:15 – 07:45 Breakfast
07:45 – 08:00 Journal + Plan
08:00 – 09:00 Travel / Revision
09:00 – 12:20 Summer Internship Presentation I
12:20 – 01:00 Lunch
02:10 – 03:00 Mine Hazards & Rescue / Novel Method of Mining
03:00 – 03:50 Mine Economics
03:50 – 04:40 U/G Metal Mining
05:00 – 06:30 Football
07:00 – 07:30 Dinner
07:30 – 09:00 SQL (Primary Focus)
09:00 – 09:30 GATE Preparation
09:30 – 09:50 Communication Skills
09:50 – 10:10 Python Practice
10:10 – 10:30 Journal
11:00 Sleep
🗓 Tuesday
06:45 – 07:15 Wake Up
07:15 – 08:00 Breakfast + Journal
08:00 – 09:30 Travel / Revision
09:50 – 10:40 Blasting Technology
11:30 – 12:20 Library
12:20 – 01:00 Lunch
02:10 – 03:00 OE (RS & GIS)
03:00 – 04:40 Advanced Mine Surveying
05:00 – 06:30 Football
07:30 – 09:00 SQL
09:00 – 09:30 GATE
09:30 – 09:50 Communication Skills
09:50 – 10:10 Python Practice
10:10 – 10:30 Journal
🗓 Wednesday
06:45 – 07:15 Wake Up
07:15 – 08:00 Morning Routine
08:00 – 10:20 Revision / Travel
10:40 – 11:30 Maths III
11:30 – 12:20 Blasting Technology
12:20 – 01:00 Lunch
02:10 – 03:00 OE (RS & GIS)
03:00 – 03:50 Rock Mechanics
04:40 – 05:30 Faculty Advisor
05:45 – 07:00 Football
07:30 – 09:00 SQL
09:00 – 09:30 GATE
09:30 – 09:50 Communication Skills
09:50 – 10:10 Python Practice
10:10 – 10:30 Journal
🗓 Thursday
06:45 – 07:15 Wake Up
07:15 – 08:00 Morning Routine
08:00 – 09:30 Revision
09:50 – 10:40 Mine Hazards & Rescue / Novel Method of Mining
10:40 – 11:30 Engineering Material
12:20 – 01:00 Lunch
02:10 – 03:50 Rock Mechanics Lab / Blasting Lab
03:50 – 04:40 U/G Metal Mining
05:00 – 06:30 Football
07:30 – 09:00 SQL
09:00 – 09:30 GATE
09:30 – 09:50 Communication Skills
09:50 – 10:10 Python Practice
10:10 – 10:30 Journal
🗓 Friday
06:45 – 07:15 Wake Up
07:15 – 08:00 Morning Routine
08:00 – 10:20 Revision
10:40 – 11:30 Rock Mechanics
11:30 – 12:20 Blasting Lab
12:20 – 01:00 Lunch
02:10 – 03:00 U/G Metal Mining
03:00 – 03:50 Rock Mechanics
05:00 – 06:30 Football / Match
07:30 – 09:00 SQL Revision
09:00 – 09:30 GATE Revision
09:30 – 09:50 Communication Skills
09:50 – 10:10 Python Practice
10:10 – 10:30 Weekly Reflection
🗓 Saturday
07:00 – 08:00 Morning Routine
08:00 – 10:00 SQL Deep Work
10:15 – 11:00 GATE
11:00 – 11:30 Communication Skills
Afternoon Free Block (TrackerOS / Resume / Reading / Friends / Rest)
05:00 – 07:00 Football
08:00 – 09:00 Python Practice
09:00 – 09:30 Journal
🗓 Sunday
07:30 – 08:30 Weekly Planning
08:30 – 10:30 SQL Revision
11:00 – 12:00 GATE Revision
Afternoon Rest / Family / Reading
05:00 – 06:30 Football
08:00 – 08:30 Communication Skills
08:30 – 09:00 Weekly Journal
09:00 onwards Prepare for Monday"""

day_map = {
    "Monday": 1, "Tuesday": 2, "Wednesday": 3, "Thursday": 4, 
    "Friday": 5, "Saturday": 6, "Sunday": 7
}

current_day = 1
blocks = defaultdict(list)
pm_flag = False

def get_category(label):
    label_lower = label.lower()
    college_keywords = ["presentation", "internship", "mine", "mining", "economics", "blasting", "library", "oe", "rs & gis", "surveying", "maths", "rock mechanics", "faculty advisor", "material", "lab", "metal"]
    focus_keywords = ["sql", "gate", "communication", "python", "deep work", "revision"]
    
    for k in college_keywords:
        if k in label_lower: return "college"
    for k in focus_keywords:
        if k in label_lower: return "focus"
        
    return "routine"

for line in text.split('\n'):
    line = line.strip()
    if not line: continue
    if '🗓' in line:
        day_str = line.replace('🗓', '').strip()
        current_day = day_map.get(day_str, current_day)
        pm_flag = False
        continue
        
    match = re.match(r'(\d{2}:\d{2})\s*[–-]\s*(\d{2}:\d{2})\s+(.*)', line)
    if match:
        start, end, label = match.groups()
        sh, sm = map(int, start.split(':'))
        eh, em = map(int, end.split(':'))
        
        # State-based AM/PM conversion
        if sh == 12: pm_flag = True
        if sh >= 1 and sh <= 5 and not pm_flag:
            sh += 12
            eh += 12
            pm_flag = True
            
        if pm_flag and sh < 12 and (sh >= 1 or sh <= 11):
            sh += 12
        if pm_flag and eh < 12 and (eh >= 1 or eh <= 11):
            eh += 12
            
        if sh == 24: sh = 0
        if eh == 24: eh = 0
        
        start_24 = f"{sh:02d}:{sm:02d}"
        end_24 = f"{eh:02d}:{em:02d}"
        
        cat = get_category(label)
        key = (start_24, end_24, label, cat)
        blocks[key].append(current_day)
        
    elif re.match(r'11:00\s+Sleep', line):
        blocks[("23:00", "23:59", "Sleep", "routine")].append(current_day)

out_kt = "val initialBlocks = listOf(\n"
for (start, end, label, cat), days in blocks.items():
    days_list = ", ".join(map(str, sorted(list(set(days)))))
    out_kt += f'    RoutineBlock(id = UUID.randomUUID().toString(), label = "{label}", startTime = "{start}", endTime = "{end}", category = "{cat}", days = listOf({days_list}), createdAt = Instant.now().toString()),\n'
out_kt += ")\n"

print(out_kt)
