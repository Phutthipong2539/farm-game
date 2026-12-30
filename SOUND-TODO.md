# SOUND TODO — Farm 0.11

ฐานตรวจ: `90037d0` (`dev-0.11`)

| จุดในโค้ด | รายการค้าง |
|---|---|
| `MainActivity.submitLogin()` — บันทึกการเข้าสู่ระบบไม่สำเร็จ (`commit()` คืน false) | แก้แล้วใน `61b591c`: เรียกเสียง `button.ogg` เดิมผ่าน `playFarmFeedbackCue()` |

## รอเฟสออนไลน์ — ไม่กั้นบิลด์ 0.11

| จุดในโค้ด | สถานะ |
|---|---|
| `MainActivity.playOnlineAudioCue(OnlineAudioEvent)` | มีการจับคู่เหตุการณ์กับเสียงเดิม แต่ยังไม่มีตัวเรียกจากบริการออนไลน์ จึงยังยืนยันการเล่นจริงไม่ได้ |
| `MainActivity.onlineFriendPresence(...)` และ `OnlineFriendPresence.openFriendMap()` / `walkToFriend()` | มีทางส่งเสียงเดิมเข้าแอปแล้ว แต่ยังไม่มีหน้าจอหรือบริการจริงเรียกตัวเชื่อมนี้ |

ไฟล์ที่โครงออนไลน์กำหนดไว้มีอยู่ใน assets: `launch.ogg`, `walk.mp3`, `tractor-done.ogg`, `credit-grant.mp3`, `button.ogg` ไม่ต้องเชื่อมหน้าจอหรือเซิร์ฟเวอร์ในเฟสออฟไลน์

24 ชื่อไฟล์เสียงที่ MainActivity อ้างตรงมีอยู่ใน assets ตามผลตรวจเดิม รายการข้างต้นเป็นจุดเรียกเสียงที่ค้าง ไม่ใช่ไฟล์หาย และยังไม่ใช่ผลตรวจครอบคลุมทั้งแอป ไม่เพิ่มหรือเปลี่ยนไฟล์เสียงในคอมมิตนี้

## ตรวจออฟไลน์แล้ว — ไม่ต้องตรวจซ้ำ

- `90037d0`: จัดส่งเมล็ดเมื่อคลังเต็ม แจ้งครั้งเดียวและเก็บรายการเดิม
- `9a29b29`: หุ่นยนต์พักเก็บเกี่ยวเมื่อแปลงติดปัญหา แจ้งผ่าน `notice()`
- ดูแลสัตว์: รักษา 5 บาท วัคซีน 3 บาท ตรงยอดหัก และกดตัวเลือกแล้วมีเสียงเดิม
- `f6958e5`: ปุ่มยกแปลงระบุ 3 บาทในเกม
- `4822aee`: ปุ่มซ่อมโรงเรือนและซ่อมผนังระบุ 6 บาทในเกม ตรงยอดหักเดิม
- `58618a6`: แนวพืชไล่แมลงแสดง 2 บาทตรงยอดหักและมีเสียงเดิม; รั้วรังผึ้ง 3 บาทตรงยอดหักและเปิดกล่องพร้อมเสียงเดิม
- `walkArea()`: เดินสำเร็จใช้ `walk.mp3`; รถไถยังขับอยู่ ทางชำรุด หรือประตูปิด แจ้งผ่าน `notice()`
- `removeThreat()`: ถอนวัชพืชและกำจัดแมลงมีเสียงเฉพาะ; เมื่อไม่พบปัญหาแจ้งผ่าน `notice()`

- ตรวจเพิ่มเติม: รถไถใช้ WAV เดิมตอนสตาร์ท/ดับ ปั๊มน้ำใช้ `water-pump.mp3` และสถานะปฏิเสธใช้ `notice()`; ให้อาหารสัตว์ด้วยมือแสดงค่า `FEED[i]` เป็นบาทตรงยอดหัก และมีเสียงอาหารกับเสียงสัตว์
- คลุมดินด้วยฟาง: เพิ่มกล่องยืนยันราคา 1 บาทในเกมก่อนหัก เส้นทางสำเร็จ/ปฏิเสธยังแจ้งผ่าน `notice()` และยกเลิกใช้เสียงปุ่มเดิม

- ตรวจจากซอร์ส: พายุทำให้โรงเรือน/ทางเดิน/ไฟฟ้าเสียหาย, น้ำหรือออกซิเจนต่ำในบ่อปลา, สัตว์บาดเจ็บจากพายุ, หนูกินผลผลิต และผู้ซื้อยกเลิกออเดอร์ ใช้ `recordFarmEvent()` เดิม
- กล้องพบสัตว์ป่าและพืชโตช้าลงใช้ `notice()`; รังผึ้งถูกรบกวนใช้ `recordFarmEvent()`. แปลงพร้อมเก็บ ปัญหาในแปลง ผลผลิตสัตว์พร้อมเก็บ สินค้าแปรรูปพร้อมเก็บ และสัตว์หิวมีเส้นทางแจ้งเดิม ไม่เพิ่มเสียงใหม่

- ให้อาหารตามเวลา: หน้าตั้งเวลาแสดงค่าอาหารต่อตัวต่อครั้งเป็นบาทจาก `FEED[i]` ตัวเดียวกับยอดหักจริง; การตอบกลับคำขอสิทธิ์แจ้งเตือน Android มีเสียงปุ่มเดิมทั้งเมื่ออนุญาตและปฏิเสธ

- ยกเลิกตัวเลือกเวลาให้อาหาร (ปุ่มยกเลิก/ย้อนกลับที่ยกเลิกกล่อง): ใช้เสียง `button.ogg` เดิมผ่าน `playFarmFeedbackCue()` ไม่บันทึกเวลาใหม่

## ดัชนีคัดกรองก่อนบิลด์ — `2004a0e`

รายการนี้เป็นจุดอ้างอิงจาก MainActivity.java ที่พบคำเกี่ยวกับตัวจัดการ UI เหตุการณ์ หรือเงินบาท ไม่ใช่รายการบั๊กหรือผลตรวจครบทุกแขนง เมธอดเดียวอาจมีหลายแขนง และบางเมธอดมีผลตรวจเดิมแล้ว ให้ข้ามแขนงที่ปิดแล้วตามบันทึกด้านบน

- `selectPlot` — บรรทัด 24, 25, 26, 27
- `initAudio` — บรรทัด 37
- `screen` — บรรทัด 52
- `choose` — บรรทัด 115
- `farmDock` — บรรทัด 122, 127
- `tickOrder` — บรรทัด 155
- `finishOrder` — บรรทัด 156
- `updateOrderStatus` — บรรทัด 157
- `marketStall` — บรรทัด 158
- `factoryArea` — บรรทัด 164
- `buyFactory` — บรรทัด 165
- `startFactory` — บรรทัด 166
- `collectFactory` — บรรทัด 167
- `factoryMarket` — บรรทัด 168
- `animalShop` — บรรทัด 179
- `animalPens` — บรรทัด 180
- `collectAnimal` — บรรทัด 182
- `animalMarket` — บรรทัด 183
- `notice` — บรรทัด 185
- `recordFarmEvent` — บรรทัด 204
- `addPlotTagDialog` — บรรทัด 220, 221, 222
- `walkZones` — บรรทัด 227
- `page` — บรรทัด 249, 250, 254, 256
- `showGoalNews` — บรรทัด 281
- `goalsPage` — บรรทัด 282
- `claimGoal` — บรรทัด 283
- `vol` — บรรทัด 285
- `plotBaseLabel` — บรรทัด 287
- `buyFertilizer` — บรรทัด 301
- `fertilize` — บรรทัด 302
- `centerRound` — บรรทัด 334, 335
- `autoRemoveThreat` — บรรทัด 361
- `plantAll` — บรรทัด 362
- `moistureControls` — บรรทัด 368
- `farmProblems` — บรรทัด 375
- `showFarmProblem` — บรรทัด 378, 380, 381, 382, 383, 384, 385, 386, 387, 388, 389, 390, 391, 392, 393, 394, 395, 396, 397, 398, 399
- `isolationPanel` — บรรทัด 404, 405
- `drainWetPlot` — บรรทัด 409
- `tractorWeed` — บรรทัด 412
- `rotationPanel` — บรรทัด 413
- `pestDosePanel` — บรรทัด 414
- `buildWildFence` — บรรทัด 415
- `vetPanel` — บรรทัด 416
- `vetJourney` — บรรทัด 418
- `pondPanel` — บรรทัด 422
- `collectPondRain` — บรรทัด 423
- `elevateAnimals` — บรรทัด 424
- `coldPanel` — บรรทัด 426
- `spoilLooseLots` — บรรทัด 427
- `transplantPanel` — บรรทัด 430, 432, 434, 436
- `cleanPens` — บรรทัด 439
- `trimShade` — บรรทัด 443
- `generatorPanel` — บรรทัด 445
- `repairPath` — บรรทัด 446
- `feedQualityPanel` — บรรทัด 447
- `fastCashPanel` — บรรทัด 448
- `plotPlanner` — บรรทัด 449
- `expirePacked` — บรรทัด 461
- `buildingPlanner` — บรรทัด 462
- `farmProblemsTwo` — บรรทัด 466
- `problemTwoAction` — บรรทัด 473, 474, 479
- `protectSelected` — บรรทัด 485
- `branchCare` — บรรทัด 486
- `fishPanel` — บรรทัด 487
- `hivePanel` — บรรทัด 488
- `useTractorFuel` — บรรทัด 491
- `fuelPanel` — บรรทัด 492
- `rodentPanel` — บรรทัด 493
- `pollinationPanel` — บรรทัด 494
- `digDrain` — บรรทัด 495
- `injuryPanel` — บรรทัด 496
- `reserveSeedPanel` — บรรทัด 498
- `workerPanel` — บรรทัด 499
- `tickProblemTwo` — บรรทัด 504, 505, 506, 507
- `wetScorch` — บรรทัด 513
- `orderSeed` — บรรทัด 515
- `settingsCategory` — บรรทัด 530, 531, 532, 533, 534, 535, 536, 537
- `profileSettings` — บรรทัด 539
- `soundSettings` — บรรทัด 542
- `adjustSound` — บรรทัด 546
- `eyeSettings` — บรรทัด 549
- `tickEyeBreak` — บรรทัด 550
- `creditDraftPanel` — บรรทัด 612
- `creditDraftAmount` — บรรทัด 620, 622, 623, 629, 633, 634, 635
- `authorizeLocalCredit` — บรรทัด 645, 647
- `onActivityResult` — บรรทัด 653, 655, 656, 658
- `incidentPanel` — บรรทัด 665
- `saveIncidentCheckpoint` — บรรทัด 670, 671
- `restoreIncidentCheckpoint` — บรรทัด 674
- `incidentStatus` — บรรทัด 684
- `farmTech` — บรรทัด 688, 690
- `chooseRobotSeed` — บรรทัด 693, 695, 698, 699, 701
- `tickSowingRobot` — บรรทัด 706, 707, 712
- `powerControls` — บรรทัด 728
- `greenhouseControls` — บรรทัด 734
- `farmInfo` — บรรทัด 736
- `animalScan` — บรรทัด 746, 747
- `sowPlot` — บรรทัด 769
- `varietyHistory` — บรรทัด 775
- `farmMoney` — บรรทัด 796
- `farmLedger` — บรรทัด 805
- `gradeReport` — บรรทัด 811
- `wildlifeCamera` — บรรทัด 837
- `localDevicePanel` — บรรทัด 841, 843, 844
- `waterQualityPanel` — บรรทัด 851
- `techTwo` — บรรทัด 857
- `tickTechTwo` — บรรทัด 864, 868
- `extraTech` — บรรทัด 888, 890
- `androidAlertPanel` — บรรทัด 901, 905
- `techMessage` — บรรทัด 917
- `tankPanel` — บรรทัด 919
- `sprayDrone` — บรรทัด 921
- `gatePanel` — บรรทัด 924
- `packPanel` — บรรทัด 952
- `packGoods` — บรรทัด 959
- `animalTags` — บรรทัด 964, 965
- `moveHerd` — บรรทัด 990, 995
- `odorCareTwo` — บรรทัด 997
- `fruitCareTwo` — บรรทัด 998
- `solarCareTwo` — บรรทัด 999
- `recipeCareTwo` — บรรทัด 1001
- `publicityTwo` — บรรทัด 1002
- `startPublicityTwo` — บรรทัด 1003
- `odorPanel` — บรรทัด 1005
- `stageCloud` — บรรทัด 1008
- `recyclePanel` — บรรทัด 1010
- `farmWeather` — บรรทัด 1041
- `smartInventory` — บรรทัด 1047
- `surveyDrone` — บรรทัด 1057
- `tickHarvestRobot` — บรรทัด 1065
- `waterAll` — บรรทัด 1077
- `harvestAll` — บรรทัด 1091, 1092
- `draw` — บรรทัด 1095

- `settingsCategory()` และ `profileSettings()`: เติมเสียงปุ่มเดิมให้ 5 แขนงที่ยังไม่มีบันทึกผล ได้แก่ สลับการเก็บประวัติ เปิดกล่องล้างประวัติ ยืนยันล้างประวัติ ออกจากระบบแบบออฟไลน์ และบันทึกโปรไฟล์ ไม่เพิ่มไฟล์เสียง

- กล่องช่องทางระบายสินค้าหลังออเดอร์ถูกยกเลิก: ตอนเปิดใช้เสียงปุ่มเดิมแล้ว (แยกจากเสียงแจ้งเหตุยกเลิกออเดอร์ที่ปิดไปแล้ว)
