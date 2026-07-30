import uuid
path = r'D:\Big Project\Cadence\app\src\main\java\com\sumeet\cadence\ui\viewmodel\SchedulePopulator.kt'
with open(path, 'r', encoding='utf-8') as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    while 'UUID.randomUUID().toString()' in line:
        uid = str(uuid.uuid4())
        line = line.replace('UUID.randomUUID().toString()', f'"{uid}"', 1)
    new_lines.append(line)

with open(path, 'w', encoding='utf-8') as f:
    f.writelines(new_lines)
print('Done!')
