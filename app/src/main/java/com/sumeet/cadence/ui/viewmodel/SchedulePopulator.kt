package com.sumeet.cadence.ui.viewmodel

import com.sumeet.cadence.data.repository.RoutineRepository
import com.sumeet.cadence.data.model.RoutineBlock
import java.util.UUID
import java.time.Instant

suspend fun populateInitialSchedule(repository: RoutineRepository) {
    val blocks = listOf(
        RoutineBlock(id = "48d0516f-ada1-4b59-a1f0-65f20e8ab5f9", label = "Wake Up", startTime = "06:45", endTime = "07:15", category = "routine", days = listOf(1, 2, 3, 4, 5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "140c35a0-fd51-4dae-ab27-47e32e6997ac", label = "Breakfast", startTime = "07:15", endTime = "07:45", category = "routine", days = listOf(1), createdAt = Instant.now().toString()),
        RoutineBlock(id = "2b8a8484-6440-439a-9eff-cd4aa1ca2b44", label = "Journal + Plan", startTime = "07:45", endTime = "08:00", category = "routine", days = listOf(1), createdAt = Instant.now().toString()),
        RoutineBlock(id = "18af64ca-b79e-4a5a-83ab-b1b9d5acf20b", label = "Morning Routine", startTime = "07:15", endTime = "08:00", category = "routine", days = listOf(2, 3, 4, 5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "d993a81a-b0fd-4508-bb3e-0d2f5e8e2fc2", label = "Morning Routine", startTime = "07:00", endTime = "08:00", category = "routine", days = listOf(6), createdAt = Instant.now().toString()),
        RoutineBlock(id = "9bc95046-194c-40d3-813c-21f0e1a3020b", label = "Travel / Revision", startTime = "08:00", endTime = "09:00", category = "focus", days = listOf(1), createdAt = Instant.now().toString()),
        RoutineBlock(id = "f31fbf91-4806-4ddf-82ec-4077d8707d4b", label = "Travel / Revision", startTime = "08:00", endTime = "09:30", category = "focus", days = listOf(2, 4), createdAt = Instant.now().toString()),
        RoutineBlock(id = "b3bdcea8-2e74-4798-aa36-dc651420952c", label = "Revision", startTime = "08:00", endTime = "10:20", category = "focus", days = listOf(3, 5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "f22a7605-da0c-4b41-a89f-5e80b67bd1a5", label = "Summer Internship Presentation I", startTime = "09:00", endTime = "12:20", category = "college", days = listOf(1), createdAt = Instant.now().toString()),
        RoutineBlock(id = "6aca5403-6b30-441a-a837-dd7e25e131ea", label = "Lunch", startTime = "12:20", endTime = "13:00", category = "routine", days = listOf(1, 2, 3, 4, 5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "46b28eaf-dec1-4e7a-9103-e8e63386bcea", label = "Mine Hazards & Rescue / Novel Method of Mining", startTime = "14:10", endTime = "15:00", category = "college", days = listOf(1), createdAt = Instant.now().toString()),
        RoutineBlock(id = "ae254715-f7d8-4a18-87d1-9b8ace5a809d", label = "Mine Hazards & Rescue / Novel Method of Mining", startTime = "09:50", endTime = "10:40", category = "college", days = listOf(4), createdAt = Instant.now().toString()),
        RoutineBlock(id = "e05cc3f3-95ec-45b4-ae40-ef8edec85965", label = "Mine Economics", startTime = "15:00", endTime = "15:50", category = "college", days = listOf(1), createdAt = Instant.now().toString()),
        RoutineBlock(id = "2bd06595-fd34-40ec-aa0c-43d7916dabaa", label = "U/G Metal Mining", startTime = "15:50", endTime = "16:40", category = "college", days = listOf(1, 4), createdAt = Instant.now().toString()),
        RoutineBlock(id = "c24b3330-4c52-4947-8d34-1e9d707de9c6", label = "U/G Metal Mining", startTime = "14:10", endTime = "15:00", category = "college", days = listOf(5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "37c60495-cd7d-42f7-8f10-18cc9cb1d88f", label = "Football", startTime = "17:00", endTime = "18:30", category = "routine", days = listOf(1, 2, 4, 5, 7), createdAt = Instant.now().toString()),
        RoutineBlock(id = "60ee1083-90dd-4bd2-a143-01fa49642ab6", label = "Football", startTime = "17:45", endTime = "19:00", category = "routine", days = listOf(3), createdAt = Instant.now().toString()),
        RoutineBlock(id = "1f9e6caa-ed12-4945-b8de-58de0fd93506", label = "Football", startTime = "17:00", endTime = "19:00", category = "routine", days = listOf(6), createdAt = Instant.now().toString()),
        RoutineBlock(id = "380a69f0-de7d-45d5-8eb9-b6575d6223bf", label = "Dinner", startTime = "19:00", endTime = "19:30", category = "routine", days = listOf(1), createdAt = Instant.now().toString()),
        RoutineBlock(id = "00b3891e-6595-48a5-a9d6-569c7908c7f0", label = "SQL", startTime = "19:30", endTime = "21:00", category = "focus", days = listOf(1, 2, 3, 4, 5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "956b774d-1f3a-4db6-b80a-f24d6032a44c", label = "SQL Deep Work", startTime = "08:00", endTime = "10:00", category = "focus", days = listOf(6), createdAt = Instant.now().toString()),
        RoutineBlock(id = "51c8a00e-59c3-45ae-a61f-e9f7200a15ce", label = "SQL Revision", startTime = "08:30", endTime = "10:30", category = "focus", days = listOf(7), createdAt = Instant.now().toString()),
        RoutineBlock(id = "693badcc-2244-474b-b525-5556fd412402", label = "GATE Preparation", startTime = "21:00", endTime = "21:30", category = "focus", days = listOf(1, 2, 3, 4, 5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "4262df96-7d71-480c-9d40-f4e5f15f2210", label = "GATE", startTime = "10:15", endTime = "11:00", category = "focus", days = listOf(6), createdAt = Instant.now().toString()),
        RoutineBlock(id = "8d43913e-038c-42a9-b62e-6cab3d6ea861", label = "GATE", startTime = "11:00", endTime = "12:00", category = "focus", days = listOf(7), createdAt = Instant.now().toString()),
        RoutineBlock(id = "0be837ea-c088-410d-ab00-5c93adfa78c9", label = "Communication Skills", startTime = "21:30", endTime = "21:50", category = "focus", days = listOf(1, 2, 3, 4, 5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "80915a98-5cfa-4ae1-8027-4fbe83647d8b", label = "Communication Skills", startTime = "11:00", endTime = "11:30", category = "focus", days = listOf(6), createdAt = Instant.now().toString()),
        RoutineBlock(id = "ec856eb9-53e9-4f59-97ea-90e4d60cf65c", label = "Communication Skills", startTime = "20:00", endTime = "20:30", category = "focus", days = listOf(7), createdAt = Instant.now().toString()),
        RoutineBlock(id = "eab2d6e5-32c8-4186-bc0d-b6c44db18889", label = "Python Practice", startTime = "21:50", endTime = "22:10", category = "focus", days = listOf(1, 2, 3, 4, 5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "9c769ae4-fb83-4f9f-90b1-8d85358abcf5", label = "Python Practice", startTime = "20:00", endTime = "21:00", category = "focus", days = listOf(6), createdAt = Instant.now().toString()),
        RoutineBlock(id = "573f8279-0345-47fc-9e11-b88e47f59c7c", label = "Journal", startTime = "22:10", endTime = "22:30", category = "routine", days = listOf(1, 2, 3, 4), createdAt = Instant.now().toString()),
        RoutineBlock(id = "0d17e16f-c555-4511-838f-9317e08230bd", label = "Journal", startTime = "21:00", endTime = "21:30", category = "routine", days = listOf(6), createdAt = Instant.now().toString()),
        RoutineBlock(id = "89b151c3-20e2-4aa8-8633-acf3dc92d9d0", label = "Weekly Journal", startTime = "20:30", endTime = "21:00", category = "routine", days = listOf(7), createdAt = Instant.now().toString()),
        RoutineBlock(id = "f44fb5a9-5444-4527-a995-bf79b5f57994", label = "Weekly Reflection", startTime = "22:10", endTime = "22:30", category = "routine", days = listOf(5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "ffe1e6c9-05ac-4d0c-8988-7f47dec33d7c", label = "Sleep", startTime = "23:00", endTime = "23:59", category = "routine", days = listOf(1, 2, 3, 4, 5, 6, 7), createdAt = Instant.now().toString()),
        RoutineBlock(id = "1a9c9208-a10b-441b-87d4-9fd4d9c06ebb", label = "Blasting Technology", startTime = "09:50", endTime = "10:40", category = "college", days = listOf(2), createdAt = Instant.now().toString()),
        RoutineBlock(id = "176c67f0-52e2-4413-8ad4-43f5c98232db", label = "Blasting Technology", startTime = "11:30", endTime = "12:20", category = "college", days = listOf(3), createdAt = Instant.now().toString()),
        RoutineBlock(id = "17a956e3-1f27-4035-8ee0-d8ee3c7b7bf0", label = "Library", startTime = "11:30", endTime = "12:20", category = "college", days = listOf(2), createdAt = Instant.now().toString()),
        RoutineBlock(id = "e5856d44-4e46-47eb-aa2d-7d003e706c33", label = "OE (RS & GIS)", startTime = "14:10", endTime = "15:00", category = "college", days = listOf(2, 3), createdAt = Instant.now().toString()),
        RoutineBlock(id = "daf557de-ceb2-4d7b-9449-22eae3627f8d", label = "Advanced Mine Surveying", startTime = "15:00", endTime = "16:40", category = "college", days = listOf(2), createdAt = Instant.now().toString()),
        RoutineBlock(id = "9e1dc3ae-7156-4404-b41a-ff96b7b74b75", label = "Maths III", startTime = "10:40", endTime = "11:30", category = "college", days = listOf(3), createdAt = Instant.now().toString()),
        RoutineBlock(id = "8776c1cb-8151-4a51-91ca-bbde5ac9b247", label = "Rock Mechanics", startTime = "15:00", endTime = "15:50", category = "college", days = listOf(3, 5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "8e0acaff-7785-4b5c-9be8-3052751558b8", label = "Rock Mechanics", startTime = "10:40", endTime = "11:30", category = "college", days = listOf(5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "3440fb72-d505-42b3-96e3-28ee3dc310f2", label = "Faculty Advisor", startTime = "16:40", endTime = "17:30", category = "college", days = listOf(3), createdAt = Instant.now().toString()),
        RoutineBlock(id = "eddca7f6-db16-49d0-b997-b034b51ab878", label = "Engineering Material", startTime = "10:40", endTime = "11:30", category = "college", days = listOf(4), createdAt = Instant.now().toString()),
        RoutineBlock(id = "85cee94c-328e-4bd3-b33e-b2102665d513", label = "Rock Mechanics Lab / Blasting Lab", startTime = "14:10", endTime = "15:50", category = "college", days = listOf(4), createdAt = Instant.now().toString()),
        RoutineBlock(id = "4a9588af-67f4-4283-b7a0-6f7cfe0fa155", label = "Blasting Lab", startTime = "11:30", endTime = "12:20", category = "college", days = listOf(5), createdAt = Instant.now().toString()),
        RoutineBlock(id = "2d0d9c9b-7d01-4013-ab3a-e7a393101715", label = "Weekly Planning", startTime = "07:30", endTime = "08:30", category = "routine", days = listOf(7), createdAt = Instant.now().toString()),
        RoutineBlock(id = "a4691186-0e00-41c4-ae70-8f4673223644", label = "Prepare for Monday", startTime = "21:00", endTime = "21:30", category = "routine", days = listOf(7), createdAt = Instant.now().toString())
    )
    blocks.forEach { repository.addBlock(it) }
}
