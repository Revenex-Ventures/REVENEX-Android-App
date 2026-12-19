package com.example.data.repository

import com.example.data.model.*

object SampleData {

  val defaultProfiles = listOf(
    UserProfile(
      id = "user_principal",
      name = "Dr. Arvind Sharma",
      email = "principal@revenexschool.edu.in",
      role = UserRole.PRINCIPAL,
      designation = "Principal & Academic Director",
      phone = "+91 98110 45231",
      avatarInitials = "AS"
    ),
    UserProfile(
      id = "user_admin",
      name = "Meera Iyer",
      email = "admin@revenexschool.edu.in",
      role = UserRole.ADMIN,
      designation = "School Operations Administrator",
      phone = "+91 98110 45232",
      avatarInitials = "MI"
    ),
    UserProfile(
      id = "user_teacher",
      name = "Prof. Sunita Rao",
      email = "sunita.rao@revenexschool.edu.in",
      role = UserRole.TEACHER,
      designation = "HOD Mathematics (Class 10-A Teacher)",
      phone = "+91 97234 88120",
      avatarInitials = "SR",
      associatedClass = "10-A"
    ),
    UserProfile(
      id = "user_student",
      name = "Aarav Patel",
      email = "aarav.p10a@revenexschool.edu.in",
      role = UserRole.STUDENT,
      designation = "Student - Class 10-A",
      phone = "+91 94032 11984",
      avatarInitials = "AP",
      associatedClass = "10-A",
      associatedStudentId = "stu_1001"
    ),
    UserProfile(
      id = "user_parent",
      name = "Rajesh Patel",
      email = "rajesh.patel.biz@gmail.com",
      role = UserRole.PARENT,
      designation = "Parent of Aarav & Diya Patel",
      phone = "+91 98220 54199",
      avatarInitials = "RP",
      associatedStudentId = "stu_1001",
      associatedChildNames = listOf("Aarav Patel (10-A)", "Diya Patel (6-B)")
    )
  )

  val initialStudents = listOf(
    Student(
      id = "stu_1001",
      admissionNumber = "REV-2022-1042",
      rollNumber = 14,
      name = "Aarav Patel",
      classGrade = "10",
      division = "A",
      dob = "14/10/2009",
      gender = "Male",
      bloodGroup = "B+",
      parentName = "Rajesh Patel",
      parentPhone = "+91 98220 54199",
      parentEmail = "rajesh.patel.biz@gmail.com",
      address = "402, Shivalik Heights, MG Road, Pune, Maharashtra - 411001",
      admissionDate = "10 Jun 2022",
      attendancePercent = 94.8,
      feeStatus = FeeStatus.PENDING,
      feePendingAmount = 1450000L,
      rank = 3,
      gpa = 9.4,
      avatarColorHex = 0xFF2563EB
    ),
    Student(
      id = "stu_1002",
      admissionNumber = "REV-2022-1043",
      rollNumber = 15,
      name = "Ananya Sharma",
      classGrade = "10",
      division = "A",
      dob = "22/01/2010",
      gender = "Female",
      bloodGroup = "O+",
      parentName = "Dr. Sanjay Sharma",
      parentPhone = "+91 98230 44211",
      parentEmail = "sanjay.sharma@medmail.in",
      address = "12-B, Green Meadows, Koregaon Park, Pune",
      admissionDate = "10 Jun 2022",
      attendancePercent = 98.2,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 1,
      gpa = 9.8,
      avatarColorHex = 0xFF8B5CF6
    ),
    Student(
      id = "stu_1003",
      admissionNumber = "REV-2022-1044",
      rollNumber = 22,
      name = "Rohan Gupta",
      classGrade = "10",
      division = "A",
      dob = "05/03/2009",
      gender = "Male",
      bloodGroup = "A+",
      parentName = "Sunil Gupta",
      parentPhone = "+91 98901 12390",
      parentEmail = "sunil.gupta@tradex.com",
      address = "Flat 101, Galaxy Residency, Aundh, Pune",
      admissionDate = "10 Jun 2022",
      attendancePercent = 88.5,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 8,
      gpa = 8.6,
      avatarColorHex = 0xFF059669
    ),
    Student(
      id = "stu_1004",
      admissionNumber = "REV-2022-1045",
      rollNumber = 28,
      name = "Priya Verma",
      classGrade = "10",
      division = "A",
      dob = "18/07/2009",
      gender = "Female",
      bloodGroup = "AB+",
      parentName = "Manoj Verma",
      parentPhone = "+91 98221 99014",
      parentEmail = "manoj.verma@corpnet.in",
      address = "Row House 7, Palm Groves, Baner, Pune",
      admissionDate = "10 Jun 2022",
      attendancePercent = 96.0,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 2,
      gpa = 9.6,
      avatarColorHex = 0xFFEC4899
    ),
    Student(
      id = "stu_1005",
      admissionNumber = "REV-2022-1046",
      rollNumber = 31,
      name = "Vikram Reddy",
      classGrade = "10",
      division = "A",
      dob = "11/09/2009",
      gender = "Male",
      bloodGroup = "O-",
      parentName = "Narasimha Reddy",
      parentPhone = "+91 98225 33100",
      parentEmail = "reddy.n@buildcon.co",
      address = "501, Royal Palms, Viman Nagar, Pune",
      admissionDate = "10 Jun 2022",
      attendancePercent = 82.4,
      feeStatus = FeeStatus.OVERDUE,
      feePendingAmount = 2800000L,
      rank = 14,
      gpa = 7.8,
      avatarColorHex = 0xFFD97706
    ),
    Student(
      id = "stu_1006",
      admissionNumber = "REV-2022-1047",
      rollNumber = 34,
      name = "Kavya Deshpande",
      classGrade = "10",
      division = "A",
      dob = "03/12/2009",
      gender = "Female",
      bloodGroup = "B-",
      parentName = "Anil Deshpande",
      parentPhone = "+91 98229 11488",
      parentEmail = "anil.desh@techservices.com",
      address = "Flat 304, Emerald Court, Model Colony, Pune",
      admissionDate = "10 Jun 2022",
      attendancePercent = 91.5,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 6,
      gpa = 8.9,
      avatarColorHex = 0xFF0D9488
    ),
    Student(
      id = "stu_1007",
      admissionNumber = "REV-2022-1088",
      rollNumber = 5,
      name = "Sneha Nair",
      classGrade = "10",
      division = "B",
      dob = "19/05/2009",
      gender = "Female",
      bloodGroup = "A-",
      parentName = "Gopinath Nair",
      parentPhone = "+91 98224 55192",
      parentEmail = "gopinath.n@keralatrust.org",
      address = "22, Silver Crest, Kalyani Nagar, Pune",
      admissionDate = "10 Jun 2022",
      attendancePercent = 95.3,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 2,
      gpa = 9.5,
      avatarColorHex = 0xFF6366F1
    ),
    Student(
      id = "stu_1008",
      admissionNumber = "REV-2023-2011",
      rollNumber = 9,
      name = "Diya Patel",
      classGrade = "6",
      division = "B",
      dob = "08/08/2013",
      gender = "Female",
      bloodGroup = "B+",
      parentName = "Rajesh Patel",
      parentPhone = "+91 98220 54199",
      parentEmail = "rajesh.patel.biz@gmail.com",
      address = "402, Shivalik Heights, MG Road, Pune, Maharashtra - 411001",
      admissionDate = "12 Jun 2023",
      attendancePercent = 96.5,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 2,
      gpa = 9.3,
      avatarColorHex = 0xFFF43F5E
    ),
    Student(
      id = "stu_1009",
      admissionNumber = "REV-2021-0814",
      rollNumber = 18,
      name = "Tanvi Joshi",
      classGrade = "8",
      division = "A",
      dob = "16/04/2011",
      gender = "Female",
      bloodGroup = "O+",
      parentName = "Prashant Joshi",
      parentPhone = "+91 98902 44322",
      parentEmail = "prashant.j@finconsult.in",
      address = "Plot 44, Mayur Colony, Kothrud, Pune",
      admissionDate = "15 Jun 2021",
      attendancePercent = 93.0,
      feeStatus = FeeStatus.PENDING,
      feePendingAmount = 0L,
      rank = 1,
      gpa = 9.7,
      avatarColorHex = 0xFF0284C7
    ),
    Student(
      id = "stu_1011",
      admissionNumber = "REV-2026-0101",
      rollNumber = 1,
      name = "Kabir Mehta",
      classGrade = "1",
      division = "A",
      dob = "12/03/2019",
      gender = "Male",
      bloodGroup = "O+",
      parentName = "Rajesh Mehta",
      parentPhone = "+91 99120 44321",
      parentEmail = "rajesh.mehta@gmail.com",
      address = "1202, Heights Tower, Phase 2, Pune",
      admissionDate = "02 Apr 2026",
      attendancePercent = 95.5,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 1,
      gpa = 9.8,
      avatarColorHex = 0xFF3B82F6
    ),
    Student(
      id = "stu_1012",
      admissionNumber = "REV-2026-0102",
      rollNumber = 2,
      name = "Aria Singhal",
      classGrade = "1",
      division = "A",
      dob = "05/09/2019",
      gender = "Female",
      bloodGroup = "A+",
      parentName = "Manoj Singhal",
      parentPhone = "+91 99120 44322",
      parentEmail = "manoj.singhal@yahoo.com",
      address = "404, Green Park Residency, Pune",
      admissionDate = "02 Apr 2026",
      attendancePercent = 94.2,
      feeStatus = FeeStatus.PENDING,
      feePendingAmount = 1200000L,
      rank = 2,
      gpa = 9.5,
      avatarColorHex = 0xFF10B981
    ),
    Student(
      id = "stu_1013",
      admissionNumber = "REV-2025-0201",
      rollNumber = 1,
      name = "Vivaan Shah",
      classGrade = "2",
      division = "A",
      dob = "22/07/2018",
      gender = "Male",
      bloodGroup = "B+",
      parentName = "Amit Shah",
      parentPhone = "+91 99120 44323",
      parentEmail = "amit.shah@company.com",
      address = "Flat 9, Shivalik Building, Kothrud, Pune",
      admissionDate = "03 Apr 2025",
      attendancePercent = 93.0,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 2,
      gpa = 9.3,
      avatarColorHex = 0xFF8B5CF6
    ),
    Student(
      id = "stu_1014",
      admissionNumber = "REV-2025-0202",
      rollNumber = 2,
      name = "Kiara Sen",
      classGrade = "2",
      division = "A",
      dob = "14/11/2018",
      gender = "Female",
      bloodGroup = "O-",
      parentName = "Joy Sen",
      parentPhone = "+91 99120 44324",
      parentEmail = "joy.sen@designstudio.in",
      address = "A-201, Riverview Apartments, Pune",
      admissionDate = "03 Apr 2025",
      attendancePercent = 96.0,
      feeStatus = FeeStatus.PENDING,
      feePendingAmount = 850000L,
      rank = 1,
      gpa = 9.6,
      avatarColorHex = 0xFFEC4899
    ),
    Student(
      id = "stu_1015",
      admissionNumber = "REV-2024-0301",
      rollNumber = 1,
      name = "Reyansh Kapoor",
      classGrade = "3",
      division = "A",
      dob = "02/05/2017",
      gender = "Male",
      bloodGroup = "AB+",
      parentName = "Sanjay Kapoor",
      parentPhone = "+91 99120 44325",
      parentEmail = "sanjay.kapoor@gmail.com",
      address = "Row House 12, Palm Meadows, Baner, Pune",
      admissionDate = "05 Apr 2024",
      attendancePercent = 97.2,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 1,
      gpa = 9.7,
      avatarColorHex = 0xFFEF4444
    ),
    Student(
      id = "stu_1016",
      admissionNumber = "REV-2024-0302",
      rollNumber = 2,
      name = "Avani Malhotra",
      classGrade = "3",
      division = "A",
      dob = "19/01/2017",
      gender = "Female",
      bloodGroup = "O+",
      parentName = "Deepak Malhotra",
      parentPhone = "+91 99120 44326",
      parentEmail = "deepak.malhotra@firm.com",
      address = "Plot 89, Sopan Baug, Pune",
      admissionDate = "05 Apr 2024",
      attendancePercent = 92.5,
      feeStatus = FeeStatus.PENDING,
      feePendingAmount = 900000L,
      rank = 2,
      gpa = 9.2,
      avatarColorHex = 0xFFF59E0B
    ),
    Student(
      id = "stu_1017",
      admissionNumber = "REV-2023-0401",
      rollNumber = 1,
      name = "Aarush Goel",
      classGrade = "4",
      division = "A",
      dob = "30/08/2016",
      gender = "Male",
      bloodGroup = "A-",
      parentName = "Neeraj Goel",
      parentPhone = "+91 99120 44327",
      parentEmail = "neeraj.goel@techcorp.com",
      address = "Flat 505, Elite Towers, Wakad, Pune",
      admissionDate = "08 Apr 2023",
      attendancePercent = 94.8,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 2,
      gpa = 9.4,
      avatarColorHex = 0xFF10B981
    ),
    Student(
      id = "stu_1018",
      admissionNumber = "REV-2023-0402",
      rollNumber = 2,
      name = "Saisha Nair",
      classGrade = "4",
      division = "A",
      dob = "18/12/2016",
      gender = "Female",
      bloodGroup = "B-",
      parentName = "Suresh Nair",
      parentPhone = "+91 99120 44328",
      parentEmail = "suresh.nair@service.org",
      address = "Row House B-4, Forest Trails, Bhugaon, Pune",
      admissionDate = "08 Apr 2023",
      attendancePercent = 98.0,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 1,
      gpa = 9.9,
      avatarColorHex = 0xFFD946EF
    ),
    Student(
      id = "stu_1019",
      admissionNumber = "REV-2022-0501",
      rollNumber = 1,
      name = "Krishna Iyer",
      classGrade = "5",
      division = "A",
      dob = "11/06/2015",
      gender = "Male",
      bloodGroup = "O+",
      parentName = "Shankar Iyer",
      parentPhone = "+91 99120 44329",
      parentEmail = "shankar.iyer@bank.com",
      address = "14, Sangeet Vihar, Karve Nagar, Pune",
      admissionDate = "06 Apr 2022",
      attendancePercent = 91.6,
      feeStatus = FeeStatus.PENDING,
      feePendingAmount = 1500000L,
      rank = 3,
      gpa = 9.0,
      avatarColorHex = 0xFF6366F1
    ),
    Student(
      id = "stu_1020",
      admissionNumber = "REV-2022-0502",
      rollNumber = 2,
      name = "Riya Sharma",
      classGrade = "5",
      division = "A",
      dob = "24/09/2015",
      gender = "Female",
      bloodGroup = "A+",
      parentName = "Anil Sharma",
      parentPhone = "+91 99120 44330",
      parentEmail = "anil.sharma@consultant.in",
      address = "402, Shivneri Apartments, Aundh, Pune",
      admissionDate = "06 Apr 2022",
      attendancePercent = 95.8,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 1,
      gpa = 9.8,
      avatarColorHex = 0xFFEC4899
    ),
    Student(
      id = "stu_1021",
      admissionNumber = "REV-2020-0701",
      rollNumber = 1,
      name = "Dhruv Saxena",
      classGrade = "7",
      division = "A",
      dob = "12/04/2013",
      gender = "Male",
      bloodGroup = "B+",
      parentName = "Raj Saxena",
      parentPhone = "+91 99120 44331",
      parentEmail = "raj.saxena@freelance.com",
      address = "Plot 12, Senapati Bapat Road, Pune",
      admissionDate = "10 Jun 2020",
      attendancePercent = 96.5,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 2,
      gpa = 9.5,
      avatarColorHex = 0xFF14B8A6
    ),
    Student(
      id = "stu_1022",
      admissionNumber = "REV-2020-0702",
      rollNumber = 2,
      name = "Kavya Hegde",
      classGrade = "7",
      division = "A",
      dob = "08/10/2013",
      gender = "Female",
      bloodGroup = "AB-",
      parentName = "Nandan Hegde",
      parentPhone = "+91 99120 44332",
      parentEmail = "nandan.h@infotech.com",
      address = "Flat 1204, Highgrove Towers, Pune",
      admissionDate = "10 Jun 2020",
      attendancePercent = 97.4,
      feeStatus = FeeStatus.PENDING,
      feePendingAmount = 500000L,
      rank = 1,
      gpa = 9.7,
      avatarColorHex = 0xFFF43F5E
    ),
    Student(
      id = "stu_1023",
      admissionNumber = "REV-2018-0901",
      rollNumber = 1,
      name = "Arjun Ranade",
      classGrade = "9",
      division = "A",
      dob = "15/02/2011",
      gender = "Male",
      bloodGroup = "O+",
      parentName = "Nitin Ranade",
      parentPhone = "+91 99120 44333",
      parentEmail = "nitin.ranade@manufacturing.in",
      address = "Plot 28, Erandwane, Pune",
      admissionDate = "12 Jun 2018",
      attendancePercent = 94.0,
      feeStatus = FeeStatus.PAID,
      feePendingAmount = 0L,
      rank = 2,
      gpa = 9.3,
      avatarColorHex = 0xFF84CC16
    ),
    Student(
      id = "stu_1024",
      admissionNumber = "REV-2018-0902",
      rollNumber = 2,
      name = "Meera Deshmukh",
      classGrade = "9",
      division = "A",
      dob = "22/08/2011",
      gender = "Female",
      bloodGroup = "A+",
      parentName = "Sunil Deshmukh",
      parentPhone = "+91 99120 44334",
      parentEmail = "sunil.d@legalservices.com",
      address = "402, Shivneri Chambers, Deccan, Pune",
      admissionDate = "12 Jun 2018",
      attendancePercent = 98.1,
      feeStatus = FeeStatus.PENDING,
      feePendingAmount = 1100000L,
      rank = 1,
      gpa = 9.9,
      avatarColorHex = 0xFF06B6D4
    )
  )

  val initialTeachers = listOf(
    Teacher(
      id = "tch_201",
      employeeId = "EMP-FAC-014",
      name = "Prof. Sunita Rao",
      dob = "12/04/1982",
      gender = "Female",
      department = "Mathematics",
      designation = "Head of Department - Senior Mathematics",
      qualification = "M.Sc. Mathematics, B.Ed (Gold Medalist)",
      email = "sunita.rao@revenexschool.edu.in",
      phone = "+91 97234 88120",
      assignedClasses = listOf("10-A", "10-B", "12-Sci"),
      subjects = listOf("Higher Mathematics", "Algebra & Geometry", "Statistics"),
      weeklyPeriods = 22,
      attendancePercent = 98.4,
      experienceYears = 14,
      joiningDate = "01 Jun 2012"
    ),
    Teacher(
      id = "tch_202",
      employeeId = "EMP-FAC-008",
      name = "Dr. Rajesh Mukhopadhyay",
      dob = "05/11/1978",
      gender = "Male",
      department = "Science",
      designation = "HOD Physics & Laboratory Director",
      qualification = "Ph.D. Applied Physics, M.Sc., B.Ed",
      email = "rajesh.m@revenexschool.edu.in",
      phone = "+91 98220 11994",
      assignedClasses = listOf("10-A", "9-A", "11-Sci"),
      subjects = listOf("Physics", "Science & Technology", "Lab Practical"),
      weeklyPeriods = 20,
      attendancePercent = 96.0,
      experienceYears = 18,
      joiningDate = "15 Jun 2008"
    ),
    Teacher(
      id = "tch_203",
      employeeId = "EMP-FAC-022",
      name = "Mrs. Meenakshi Sundaram",
      dob = "24/09/1985",
      gender = "Female",
      department = "Languages",
      designation = "Senior English Educator",
      qualification = "M.A. English Literature, M.Ed",
      email = "meenakshi.s@revenexschool.edu.in",
      phone = "+91 98900 44102",
      assignedClasses = listOf("10-A", "10-B", "8-A"),
      subjects = listOf("English Literature", "Grammar & Composition"),
      weeklyPeriods = 24,
      attendancePercent = 99.1,
      experienceYears = 11,
      joiningDate = "10 Jul 2015"
    ),
    Teacher(
      id = "tch_204",
      employeeId = "EMP-FAC-031",
      name = "Mr. Vikramaditya Singh",
      dob = "19/02/1988",
      gender = "Male",
      department = "Social Studies",
      designation = "Senior Faculty - History & Civics",
      qualification = "M.A. History, B.Ed",
      email = "vikram.singh@revenexschool.edu.in",
      phone = "+91 98224 88311",
      assignedClasses = listOf("10-A", "9-A", "8-A"),
      subjects = listOf("Indian & World History", "Democratic Politics", "Economics"),
      weeklyPeriods = 21,
      attendancePercent = 94.5,
      experienceYears = 9,
      joiningDate = "05 Jun 2017"
    ),
    Teacher(
      id = "tch_205",
      employeeId = "EMP-FAC-045",
      name = "Mrs. Priya Kulkarni",
      dob = "08/07/1990",
      gender = "Female",
      department = "Computer Science",
      designation = "Faculty - IT, Coding & AI",
      qualification = "M.C.A., B.Ed",
      email = "priya.kulkarni@revenexschool.edu.in",
      phone = "+91 97654 32190",
      assignedClasses = listOf("10-A", "9-A", "8-A", "7-A"),
      subjects = listOf("Computer Science", "Python Programming", "AI Fundamentals"),
      weeklyPeriods = 18,
      attendancePercent = 97.2,
      experienceYears = 7,
      joiningDate = "18 Jun 2019"
    ),
    Teacher(
      id = "tch_206",
      employeeId = "EMP-FAC-050",
      name = "Mr. Amit Deshmukh",
      dob = "30/10/1986",
      gender = "Male",
      department = "Physical Education",
      designation = "Sports Director & Chief Coach",
      qualification = "M.P.Ed, NIS Certified Athletics Coach",
      email = "amit.d@revenexschool.edu.in",
      phone = "+91 98227 66014",
      assignedClasses = listOf("All Grades"),
      subjects = listOf("Physical Education", "Football Coaching", "Yoga & Wellness"),
      weeklyPeriods = 26,
      attendancePercent = 100.0,
      experienceYears = 12,
      joiningDate = "01 Aug 2014"
    )
  )

  val initialFeeRecords = listOf(
    FeeRecord(
      id = "fee_1001",
      studentId = "stu_1001",
      studentName = "Aarav Patel",
      classGrade = "10",
      division = "A",
      tuitionFee = 4200000L,
      examFee = 450000L,
      transportFee = 1200000L,
      labLibraryFee = 600000L,
      discountScholarship = 0L,
      totalFee = 6450000L,
      paidAmount = 5000000L,
      status = FeeStatus.PENDING,
      dueDate = "15 Sep 2026",
      lastPaymentDate = "10 Jul 2026",
      transactions = listOf(
        FeePaymentTransaction(
          transactionId = "TXN-REV-984210",
          receiptNo = "REC-2026-0842",
          amount = 5000000L,
          date = "10 Jul 2026",
          method = "UPI (Google Pay / HDFC)",
          status = "SUCCESS",
          feeHead = "Term 1 Tuition + Lab Fee"
        )
      )
    ),
    FeeRecord(
      id = "fee_1002",
      studentId = "stu_1002",
      studentName = "Ananya Sharma",
      classGrade = "10",
      division = "A",
      tuitionFee = 4200000L,
      examFee = 450000L,
      transportFee = 1200000L,
      labLibraryFee = 600000L,
      discountScholarship = 500000L, // Academic Merit Scholarship
      totalFee = 5950000L,
      paidAmount = 5950000L,
      status = FeeStatus.PAID,
      dueDate = "15 Sep 2026",
      lastPaymentDate = "05 Jun 2026",
      transactions = listOf(
        FeePaymentTransaction(
          transactionId = "TXN-REV-941032",
          receiptNo = "REC-2026-0119",
          amount = 5950000L,
          date = "05 Jun 2026",
          method = "Net Banking (SBI Corp)",
          status = "SUCCESS",
          feeHead = "Full Year Advance Settlement"
        )
      )
    ),
    FeeRecord(
      id = "fee_1005",
      studentId = "stu_1005",
      studentName = "Vikram Reddy",
      classGrade = "10",
      division = "A",
      tuitionFee = 4200000L,
      examFee = 450000L,
      transportFee = 1200000L,
      labLibraryFee = 600000L,
      discountScholarship = 0L,
      totalFee = 6450000L,
      paidAmount = 3650000L,
      status = FeeStatus.OVERDUE,
      dueDate = "15 Aug 2026",
      lastPaymentDate = "15 Apr 2026",
      transactions = listOf(
        FeePaymentTransaction(
          transactionId = "TXN-REV-812004",
          receiptNo = "REC-2026-0044",
          amount = 3650000L,
          date = "15 Apr 2026",
          method = "Credit Card (ICICI)",
          status = "SUCCESS",
          feeHead = "Term 1 Initial Deposit"
        )
      )
    )
  )

  val initialReportCards = listOf(
    ReportCard(
      id = "rep_1001",
      studentId = "stu_1001",
      studentName = "Aarav Patel",
      classGrade = "10",
      division = "A",
      rollNumber = 14,
      term = "Term 1 Summative Assessment 2026",
      academicYear = "2026-2027",
      scores = listOf(
        SubjectScore("Mathematics", 100, 96, "A1", "Exceptional analytical clarity in quadratic equations."),
        SubjectScore("Physics & Chemistry", 100, 92, "A1", "Strong conceptual depth & accurate lab experiments."),
        SubjectScore("English Literature", 100, 88, "A2", "Creative writing is vibrant; brush up on grammar."),
        SubjectScore("Social Science", 100, 90, "A1", "Excellent grasp of historical timelines and civics."),
        SubjectScore("Computer Science (Python)", 100, 98, "A1", "Top scorer in data structures and algorithmic logic."),
        SubjectScore("Hindi (Second Language)", 100, 85, "A2", "Good expression and comprehension skills.")
      ),
      attendanceRate = 94.8,
      rankInClass = 3,
      totalStudents = 42,
      principalRemark = "Aarav demonstrates outstanding academic diligence and leadership qualities. Keep up the high standard!",
      issueDate = "24 Aug 2026",
      published = true
    ),
    ReportCard(
      id = "rep_1002",
      studentId = "stu_1002",
      studentName = "Ananya Sharma",
      classGrade = "10",
      division = "A",
      rollNumber = 15,
      term = "Term 1 Summative Assessment 2026",
      academicYear = "2026-2027",
      scores = listOf(
        SubjectScore("Mathematics", 100, 99, "A1", "Flawless score and neat presentation."),
        SubjectScore("Physics & Chemistry", 100, 98, "A1", "Exemplary lab performance and precision."),
        SubjectScore("English Literature", 100, 95, "A1", "Outstanding vocabulary and poetic analysis."),
        SubjectScore("Social Science", 100, 96, "A1", "In-depth case analysis in economics."),
        SubjectScore("Computer Science (Python)", 100, 100, "A1", "Perfect score in coding assignments."),
        SubjectScore("Hindi (Second Language)", 100, 94, "A1", "Excellent literary interpretation.")
      ),
      attendanceRate = 98.2,
      rankInClass = 1,
      totalStudents = 42,
      principalRemark = "Star pupil with exemplary discipline and academic mastery across all disciplines.",
      issueDate = "24 Aug 2026",
      published = true
    )
  )

  /** Demo dates are relative to the day the app is opened, never a fixed August. */
  private fun demoDay(daysFromToday: Int): String =
    java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.US).format(
      java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, daysFromToday) }.time
    )

  val initialAssignments = listOf(
    HomeworkAssignment(
      id = "hw_101",
      title = "Quadratic Equations & AP Problem Set 4.2",
      subject = "Mathematics",
      classGrade = "10",
      division = "A",
      teacherName = "Prof. Sunita Rao",
      assignedDate = demoDay(-6),
      dueDate = demoDay(-2),
      instructions = "Solve questions 1 through 18 from Exercise 4.2. Show all derivation steps for the quadratic formula and write the final answers in standard form.",
      attachmentName = "Math_10A_HW_Ex4.2.pdf",
      maxPoints = 25,
      isCompletedByStudent = true,
      submissionStatus = "Submitted"
    ),
    HomeworkAssignment(
      id = "hw_102",
      title = "Ray Optics: Mirror ray diagrams",
      subject = "Physics",
      classGrade = "10",
      division = "A",
      teacherName = "Dr. Rajesh Mukhopadhyay",
      assignedDate = demoDay(-5),
      dueDate = demoDay(-1),
      instructions = "Draw neat scaled ray diagrams on graph sheets for all 6 object positions of concave mirrors. Calculate focal length and magnification parameters.",
      attachmentName = "Optics_Diagram_Sheet.pdf",
      maxPoints = 20,
      isCompletedByStudent = false,
      submissionStatus = "Pending"
    ),
    HomeworkAssignment(
      id = "hw_103",
      title = "Critical essay, Merchant of Venice",
      subject = "English Literature",
      classGrade = "10",
      division = "A",
      teacherName = "Mrs. Meenakshi Sundaram",
      assignedDate = demoDay(-4),
      dueDate = demoDay(3),
      instructions = "Draft a 600-word critical analysis on the court trial scene in Act IV. Explore the tension between strict statutory justice and human mercy.",
      attachmentName = "Merchant_Of_Venice_Prompt.docx",
      maxPoints = 30,
      isCompletedByStudent = false,
      submissionStatus = "Pending"
    ),
    HomeworkAssignment(
      id = "hw_104",
      title = "Python Binary Search & Bubble Sort Implementation",
      subject = "Computer Science",
      classGrade = "10",
      division = "A",
      teacherName = "Mrs. Priya Kulkarni",
      assignedDate = "24 Aug 2026",
      dueDate = "28 Aug 2026",
      instructions = "Write clean PEP-8 compliant Python scripts to perform binary search and bubble sorting on a dynamic array of student roll numbers.",
      attachmentName = "Lab_Assignment_4_SearchSort.py",
      maxPoints = 20,
      isCompletedByStudent = true,
      submissionStatus = "Graded (20/20)"
    )
  )

  val initialStudyMaterials = listOf(
    StudyMaterial(
      id = "sm_201",
      title = "Complete NCERT Exemplar Solutions - Quadratic Equations",
      subject = "Mathematics",
      classGrade = "10",
      chapter = "Chapter 4: Quadratic Equations",
      teacherName = "Prof. Sunita Rao",
      uploadDate = "20 Aug 2026",
      fileType = "PDF",
      fileSize = "3.8 MB",
      description = "Comprehensive step-by-step solutions with short-cut tricks for Board Examinations."
    ),
    StudyMaterial(
      id = "sm_202",
      title = "Electromagnetic Spectrum & Light Reflection Master Notes",
      subject = "Physics",
      classGrade = "10",
      chapter = "Chapter 10: Light - Reflection & Refraction",
      teacherName = "Dr. Rajesh Mukhopadhyay",
      uploadDate = "18 Aug 2026",
      fileType = "PDF",
      fileSize = "5.2 MB",
      description = "High-resolution ray diagrams, numerical formulas, and CBSE previous 10-year solved questions."
    ),
    StudyMaterial(
      id = "sm_203",
      title = "Python List Comprehensions & Dictionary Algorithms",
      subject = "Computer Science",
      classGrade = "10",
      chapter = "Unit 3: Data Structures in Python",
      teacherName = "Mrs. Priya Kulkarni",
      uploadDate = "15 Aug 2026",
      fileType = "PDF",
      fileSize = "2.1 MB",
      description = "Code snippets, practice questions, and sample output verification tests."
    ),
    StudyMaterial(
      id = "sm_204",
      title = "The Rise of Nationalism in Europe - Visual Mindmap",
      subject = "Social Science",
      classGrade = "10",
      chapter = "History Chapter 1",
      teacherName = "Mr. Vikramaditya Singh",
      uploadDate = "12 Aug 2026",
      fileType = "PDF",
      fileSize = "4.4 MB",
      description = "Color-coded chronological event timelines and important treaty breakdowns."
    )
  )

  val initialNotices = listOf(
    SchoolNotice(
      id = "not_301",
      title = "Term 1 Parent-Teacher Interactive Meeting (PTM) Schedule",
      content = "Dear Parents & Guardians, the Term 1 Parent-Teacher Meeting is scheduled for Saturday, 5th September 2026 from 8:30 AM to 1:30 PM. Individual time slots have been assigned class-wise. Please review your child's academic progress report and discuss subject-wise targets with faculty.",
      category = NoticeCategory.CIRCULAR,
      publishedDate = "28 Aug 2026",
      authorName = "Dr. Arvind Sharma",
      authorRole = "Principal",
      targetAudience = "All School",
      isImportant = true,
      attachmentName = "PTM_Schedule_Slot_Allocation.pdf"
    ),
    SchoolNotice(
      id = "not_302",
      title = "Revenex Annual Science, Robotics & Innovation Expo 2026",
      content = "Entries are invited from students of Classes 6 to 12 for the upcoming Annual Science & Robotics Expo on 18th September 2026. Categories include AI & Automation, Renewable Energy, Green Chemistry, and Smart City IoT models. Submit project synopses to Science HOD by 3rd Sept.",
      category = NoticeCategory.EVENT,
      publishedDate = "26 Aug 2026",
      authorName = "Dr. Rajesh Mukhopadhyay",
      authorRole = "Science Director",
      targetAudience = "Students & Parents",
      isImportant = false,
      attachmentName = "Science_Expo_Guidelines.pdf"
    ),
    SchoolNotice(
      id = "not_303",
      title = "Pre-Board Examination Schedule Announced for Class 10 & 12",
      content = "The Pre-Board 1 Timetable has been officially published on the Revenex ERP portal. Examinations commence from 21st September 2026. Hall tickets and seating plans will be issued through student logins.",
      category = NoticeCategory.EXAM,
      publishedDate = "24 Aug 2026",
      authorName = "Examination Controller",
      authorRole = "Admin",
      targetAudience = "Class 10 & 12",
      isImportant = true,
      attachmentName = "PreBoard_Timetable_2026.pdf"
    ),
    SchoolNotice(
      id = "not_304",
      title = "Ganesh Chaturthi School Holiday Notification",
      content = "The school will remain closed on Tuesday, 1st September 2026 on the auspicious occasion of Ganesh Chaturthi. Regular classes will resume on Wednesday, 2nd September as per the normal timetable.",
      category = NoticeCategory.HOLIDAY,
      publishedDate = "22 Aug 2026",
      authorName = "Administrative Office",
      authorRole = "Admin",
      targetAudience = "All School",
      isImportant = false
    )
  )

  val initialLeaveRequests = listOf(
    LeaveRequest(
      id = "lv_401",
      applicantId = "stu_1005",
      applicantName = "Vikram Reddy",
      applicantRole = UserRole.STUDENT,
      classOrDept = "10-A",
      leaveType = "Medical Leave",
      startDate = "29 Aug 2026",
      endDate = "31 Aug 2026",
      daysCount = 3,
      reason = "Severe viral fever and physician recommended bed rest. Medical certificate attached.",
      appliedDate = "27 Aug 2026",
      status = LeaveStatus.PENDING,
      approverRemark = ""
    ),
    LeaveRequest(
      id = "lv_402",
      applicantId = "tch_203",
      applicantName = "Mrs. Meenakshi Sundaram",
      applicantRole = UserRole.TEACHER,
      classOrDept = "English Department",
      leaveType = "Casual Leave",
      startDate = "02 Sep 2026",
      endDate = "03 Sep 2026",
      daysCount = 2,
      reason = "Family wedding ceremony in Chennai. Classes have been adjusted with Mr. Vikramaditya Singh.",
      appliedDate = "26 Aug 2026",
      status = LeaveStatus.APPROVED,
      approverRemark = "Approved by Principal. Proxy arrangements confirmed."
    ),
    LeaveRequest(
      id = "lv_403",
      applicantId = "stu_1001",
      applicantName = "Aarav Patel",
      applicantRole = UserRole.STUDENT,
      classOrDept = "10-A",
      leaveType = "Academic / Sports",
      startDate = "15 Sep 2026",
      endDate = "16 Sep 2026",
      daysCount = 2,
      reason = "Representing Pune District in the State Inter-School Chess Championship.",
      appliedDate = "25 Aug 2026",
      status = LeaveStatus.APPROVED,
      approverRemark = "All the best Aarav! Approved on sports duty."
    )
  )

  // Every day the demo can be opened on has a school day: the four days below are the
  // ones the reference screen was drawn from, and Friday, Saturday and Sunday are built
  // from the same period times so the home is never empty on a real device.
  private val periodTimes = listOf(
    "08:40 AM" to "09:15 AM",
    "09:15 AM" to "10:00 AM",
    "10:15 AM" to "11:00 AM",
    "11:00 AM" to "11:45 AM",
    "12:15 PM" to "01:00 PM",
    "01:00 PM" to "01:45 PM"
  )

  private fun generatedTimetable(days: List<Pair<String, List<Triple<String, String, String>>>>): List<TimetableSlot> {
    var next = 25
    return days.flatMap { (day, subjects) ->
      subjects.mapIndexed { index, (subject, teacher, room) ->
        TimetableSlot(
          "tt_${next++}", day, index + 1,
          periodTimes[index].first, periodTimes[index].second,
          subject, teacher, room, "10", "A"
        )
      }
    }
  }

  val initialTimetable = listOf(
    TimetableSlot("tt_1", "Monday", 1, "08:40 AM", "09:15 AM", "Mathematics", "Prof. Sunita Rao", "Room 204", "10", "A"),
    TimetableSlot("tt_2", "Monday", 2, "09:15 AM", "10:00 AM", "Physics", "Dr. Rajesh Mukhopadhyay", "Physics Lab", "10", "A"),
    TimetableSlot("tt_3", "Monday", 3, "10:15 AM", "11:00 AM", "English Literature", "Mrs. Meenakshi Sundaram", "Room 204", "10", "A"),
    TimetableSlot("tt_4", "Monday", 4, "11:00 AM", "11:45 AM", "Social Studies", "Mr. Vikramaditya Singh", "Room 204", "10", "A"),
    TimetableSlot("tt_5", "Monday", 5, "12:15 PM", "01:00 PM", "Computer Science", "Mrs. Priya Kulkarni", "Computer Lab 1", "10", "A"),
    TimetableSlot("tt_6", "Monday", 6, "01:00 PM", "01:45 PM", "Physical Education", "Mr. Amit Deshmukh", "Main Sports Ground", "10", "A"),

    TimetableSlot("tt_7", "Tuesday", 1, "08:30 AM", "09:15 AM", "Physics Lab", "Dr. Rajesh Mukhopadhyay", "Physics Lab", "10", "A"),
    TimetableSlot("tt_8", "Tuesday", 2, "09:15 AM", "10:00 AM", "Mathematics", "Prof. Sunita Rao", "Room 204", "10", "A"),
    TimetableSlot("tt_9", "Tuesday", 3, "10:15 AM", "11:00 AM", "Chemistry", "Dr. Shalini Rao", "Chem Lab", "10", "A"),
    TimetableSlot("tt_10", "Tuesday", 4, "11:00 AM", "11:45 AM", "English Language", "Mrs. Meenakshi Sundaram", "Room 204", "10", "A"),
    TimetableSlot("tt_11", "Tuesday", 5, "12:15 PM", "01:00 PM", "History & Civics", "Mr. Vikramaditya Singh", "Room 204", "10", "A"),
    TimetableSlot("tt_12", "Tuesday", 6, "01:00 PM", "01:45 PM", "Library / Self Study", "Librarian Mrs. Joshi", "Central Library", "10", "A"),

    TimetableSlot("tt_13", "Wednesday", 1, "08:30 AM", "09:15 AM", "English Literature", "Mrs. Meenakshi Sundaram", "Room 204", "10", "A"),
    TimetableSlot("tt_14", "Wednesday", 2, "09:15 AM", "10:00 AM", "Mathematics", "Prof. Sunita Rao", "Room 204", "10", "A"),
    TimetableSlot("tt_15", "Wednesday", 3, "10:15 AM", "11:00 AM", "Biology", "Dr. Shalini Rao", "Bio Lab", "10", "A"),
    TimetableSlot("tt_16", "Wednesday", 4, "11:00 AM", "11:45 AM", "Social Studies", "Mr. Vikramaditya Singh", "Room 204", "10", "A"),
    TimetableSlot("tt_17", "Wednesday", 5, "12:15 PM", "01:00 PM", "Computer Science", "Mrs. Priya Kulkarni", "Computer Lab 1", "10", "A"),
    TimetableSlot("tt_18", "Wednesday", 6, "01:00 PM", "01:45 PM", "Art & Craft", "Mr. Amit Deshmukh", "Art Room", "10", "A"),

    TimetableSlot("tt_19", "Thursday", 1, "08:30 AM", "09:15 AM", "Chemistry", "Dr. Shalini Rao", "Chem Lab", "10", "A"),
    TimetableSlot("tt_20", "Thursday", 2, "09:15 AM", "10:00 AM", "Physics", "Dr. Rajesh Mukhopadhyay", "Physics Lab", "10", "A"),
    TimetableSlot("tt_21", "Thursday", 3, "10:15 AM", "11:00 AM", "English Language", "Mrs. Meenakshi Sundaram", "Room 204", "10", "A"),
    TimetableSlot("tt_22", "Thursday", 4, "11:00 AM", "11:45 AM", "Mathematics", "Prof. Sunita Rao", "Room 204", "10", "A"),
    TimetableSlot("tt_23", "Thursday", 5, "12:15 PM", "01:00 PM", "History & Civics", "Mr. Vikramaditya Singh", "Room 204", "10", "A"),
    TimetableSlot("tt_24", "Thursday", 6, "01:00 PM", "01:45 PM", "Physical Education", "Mr. Amit Deshmukh", "Main Sports Ground", "10", "A")
  ) + generatedTimetable(
    listOf(
      "Friday" to listOf(
        Triple("Mathematics", "Prof. Sunita Rao", "Room 204"),
        Triple("Chemistry", "Dr. Shalini Rao", "Chem Lab"),
        Triple("English Literature", "Mrs. Meenakshi Sundaram", "Room 204"),
        Triple("Physics Lab", "Dr. Rajesh Mukhopadhyay", "Physics Lab"),
        Triple("Computer Science", "Mrs. Priya Kulkarni", "Computer Lab 1"),
        Triple("Library / Self Study", "Librarian Mrs. Joshi", "Central Library")
      ),
      "Saturday" to listOf(
        Triple("English Language", "Mrs. Meenakshi Sundaram", "Room 204"),
        Triple("Mathematics", "Prof. Sunita Rao", "Room 204"),
        Triple("Social Studies", "Mr. Vikramaditya Singh", "Room 204"),
        Triple("Biology", "Dr. Shalini Rao", "Bio Lab"),
        Triple("Physical Education", "Mr. Amit Deshmukh", "Main Sports Ground"),
        Triple("Art & Craft", "Mr. Amit Deshmukh", "Art Room")
      ),
      "Sunday" to listOf(
        Triple("Mathematics", "Prof. Sunita Rao", "Room 204"),
        Triple("Physics", "Dr. Rajesh Mukhopadhyay", "Physics Lab"),
        Triple("English Literature", "Mrs. Meenakshi Sundaram", "Room 204"),
        Triple("Chemistry", "Dr. Shalini Rao", "Chem Lab"),
        Triple("History & Civics", "Mr. Vikramaditya Singh", "Room 204"),
        Triple("Computer Science", "Mrs. Priya Kulkarni", "Computer Lab 1")
      )
    )
  )

  val initialEvents = listOf(
    SchoolEvent(
      id = "ev_501",
      title = "Term 1 Parent Teacher Meeting (PTM)",
      description = "Comprehensive one-on-one parent faculty consultation on student marks and holistic development.",
      date = "05 Sep 2026",
      time = "08:30 AM - 01:30 PM",
      location = "School Main Auditorium & Classrooms",
      category = "PTM",
      organizer = "Academic Administration"
    ),
    SchoolEvent(
      id = "ev_502",
      title = "Annual Science & Innovation Expo 2026",
      description = "Over 120 live STEM models, robotics exhibits, and green energy prototypes demonstrated by students.",
      date = "18 Sep 2026",
      time = "09:00 AM - 04:00 PM",
      location = "Revenex Innovation Wing & Quadrangle",
      category = "Science",
      organizer = "Science & Tech Department"
    ),
    SchoolEvent(
      id = "ev_503",
      title = "Inter-House Football & Athletics Tournament",
      description = "Annual sporting clash between Ganga, Yamuna, Cauvery, and Narmada houses.",
      date = "25 Sep 2026",
      time = "07:30 AM - 03:00 PM",
      location = "Olympic Size Sports Complex",
      category = "Sports",
      organizer = "Physical Education Wing"
    ),
    SchoolEvent(
      id = "ev_504",
      title = "Teachers' Day Felicitation Ceremony",
      description = "Special cultural performance and honor ceremony organized by the Student Council for teachers.",
      date = "05 Sep 2026",
      time = "02:00 PM - 04:00 PM",
      location = "Silver Jubilee Hall",
      category = "Cultural",
      organizer = "Student Prefect Council"
    )
  )

  val initialTransportRoutes = listOf(
    TransportRoute(
      id = "tr_601",
      routeNumber = "Route 04",
      routeName = "Aundh - Baner - University Circle - Campus",
      vehicleNumber = "MH-12-QX-4019",
      driverName = "Suresh Shinde",
      driverPhone = "+91 98223 88109",
      totalCapacity = 45,
      assignedStudents = 38,
      stops = listOf("Aundh D-Mart (07:15 AM)", "Baner Phata (07:30 AM)", "University Gate (07:45 AM)", "Model Colony (08:00 AM)", "School Gate (08:15 AM)"),
      pickupStartTime = "07:15 AM",
      dropStartTime = "02:15 PM",
      monthlyFare = 240000L
    ),
    TransportRoute(
      id = "tr_602",
      routeNumber = "Route 08",
      routeName = "Kothrud - Karve Road - Deccan - Campus",
      vehicleNumber = "MH-12-QX-5120",
      driverName = "Mahesh Jadhav",
      driverPhone = "+91 98220 99401",
      totalCapacity = 45,
      assignedStudents = 42,
      stops = listOf("Chandani Chowk (07:05 AM)", "Kothrud Stand (07:20 AM)", "Nal Stop (07:35 AM)", "Deccan Gymkhana (07:50 AM)", "School Gate (08:15 AM)"),
      pickupStartTime = "07:05 AM",
      dropStartTime = "02:15 PM",
      monthlyFare = 260000L
    ),
    TransportRoute(
      id = "tr_603",
      routeNumber = "Route 12",
      routeName = "Viman Nagar - Kalyani Nagar - Yerwada - Campus",
      vehicleNumber = "MH-12-QX-6088",
      driverName = "Ramesh Gaikwad",
      driverPhone = "+91 98901 23098",
      totalCapacity = 40,
      assignedStudents = 36,
      stops = listOf("Phoenix Mall (07:10 AM)", "Kalyani Bridge (07:25 AM)", "Gunjan Cinema (07:40 AM)", "School Gate (08:15 AM)"),
      pickupStartTime = "07:10 AM",
      dropStartTime = "02:15 PM",
      monthlyFare = 250000L
    )
  )

  val initialLibraryBooks = listOf(
    LibraryBook(
      id = "bk_701",
      title = "Fundamentals of Physics (11th Edition)",
      author = "David Halliday, Robert Resnick, Jearl Walker",
      isbn = "978-1119460138",
      category = "Science & Physics",
      totalCopies = 18,
      availableCopies = 12,
      shelfLocation = "Rack S-04 / Shelf B",
      issuedCount = 6
    ),
    LibraryBook(
      id = "bk_702",
      title = "Secondary School Mathematics for Class 10",
      author = "Dr. R.S. Aggarwal & V. Aggarwal",
      isbn = "978-9388704231",
      category = "Mathematics",
      totalCopies = 30,
      availableCopies = 8,
      shelfLocation = "Rack M-02 / Shelf A",
      issuedCount = 22
    ),
    LibraryBook(
      id = "bk_703",
      title = "Wings of Fire: An Autobiography",
      author = "Dr. A.P.J. Abdul Kalam & Arun Tiwari",
      isbn = "978-8173711466",
      category = "Biography & Inspiration",
      totalCopies = 25,
      availableCopies = 19,
      shelfLocation = "Rack B-01 / Shelf C",
      issuedCount = 6
    ),
    LibraryBook(
      id = "bk_704",
      title = "Introduction to Algorithms (4th Edition)",
      author = "Thomas H. Cormen, Charles E. Leiserson",
      isbn = "978-0262046305",
      category = "Computer Science",
      totalCopies = 10,
      availableCopies = 7,
      shelfLocation = "Rack CS-01 / Shelf D",
      issuedCount = 3
    )
  )

  val initialInventory = listOf(
    InventoryAsset(
      id = "inv_801",
      itemName = "BenQ 75-inch 4K Interactive Flat Panel Smart Boards",
      category = "Electronics & Smart Class",
      location = "Classrooms 10-A, 10-B, 9-A, 8-A",
      quantity = 24,
      condition = "Operational",
      purchaseDate = "15 May 2024",
      estimatedValue = 360000000L
    ),
    InventoryAsset(
      id = "inv_802",
      itemName = "Lenovo ThinkCentre Core i7 Computer Lab Workstations",
      category = "IT Hardware",
      location = "Computer Lab 1 & AI Wing",
      quantity = 60,
      condition = "Operational",
      purchaseDate = "10 Jan 2024",
      estimatedValue = 420000000L
    ),
    InventoryAsset(
      id = "inv_803",
      itemName = "Olympus Binocular Compound Lab Microscopes",
      category = "Lab Equipment",
      location = "Biology & Biotech Laboratory",
      quantity = 35,
      condition = "Operational",
      purchaseDate = "05 Aug 2023",
      estimatedValue = 52500000L
    ),
    InventoryAsset(
      id = "inv_804",
      itemName = "Nivia Pro Match Synthetic Footballs & Training Kits",
      category = "Sports Equipment",
      location = "Sports Complex Store Room",
      quantity = 40,
      condition = "Operational",
      purchaseDate = "01 Jul 2026",
      estimatedValue = 9600000L
    )
  )

  val initialNotifications = listOf(
    ErpNotification(
      id = "notif_1",
      title = "Term 1 PTM Date Scheduled",
      message = "Parent Teacher Meeting confirmed for Sat, 5th Sept 2026. Please check your slot.",
      category = NotificationCategory.ANNOUNCEMENTS,
      timestamp = "10 mins ago",
      isRead = false
    ),
    ErpNotification(
      id = "notif_2",
      title = "Fee Reminder: Term 2 Dues",
      message = "Pending tuition balance for Aarav Patel is ₹14,500 due on 15th Sep 2026.",
      category = NotificationCategory.FEES,
      timestamp = "2 hours ago",
      isRead = false,
      targetRole = UserRole.PARENT
    ),
    ErpNotification(
      id = "notif_3",
      title = "New Assignment Added",
      message = "Prof. Sunita Rao added 'Quadratic Equations Problem Set 4.2' due on 30th Aug.",
      category = NotificationCategory.HOMEWORK,
      timestamp = "Yesterday",
      isRead = true,
      targetRole = UserRole.STUDENT
    ),
    ErpNotification(
      id = "notif_4",
      title = "Leave Request Approved",
      message = "Your chess championship sports leave for 15-16 Sep has been approved by the Principal.",
      category = NotificationCategory.LEAVE,
      timestamp = "2 days ago",
      isRead = true,
      targetRole = UserRole.STUDENT
    ),
    ErpNotification(
      id = "notif_5",
      title = "Morning Attendance Alert",
      message = "Aarav Patel marked PRESENT in Class 10-A at 08:32 AM.",
      category = NotificationCategory.ATTENDANCE,
      timestamp = "Today 08:35 AM",
      isRead = true,
      targetRole = UserRole.PARENT
    )
  )

  val initialExamSchedules = listOf(
    ExamSchedule(
      id = "exam_101",
      title = "Mid-Term Examination 2026",
      term = "Term 1",
      classGrade = "10",
      startDate = "15 Sep 2026",
      endDate = "25 Sep 2026",
      isPublished = true,
      subjects = listOf(
        ExamSubject("Mathematics", "15 Sep 2026", "09:00 AM - 12:00 PM", 100, 35, "Hall A"),
        ExamSubject("Physics & Chemistry", "17 Sep 2026", "09:00 AM - 12:00 PM", 100, 35, "Hall A"),
        ExamSubject("English Language", "19 Sep 2026", "09:00 AM - 12:00 PM", 100, 35, "Hall A"),
        ExamSubject("Social Studies", "22 Sep 2026", "09:00 AM - 12:00 PM", 100, 35, "Hall A"),
        ExamSubject("Computer Applications", "25 Sep 2026", "09:00 AM - 12:00 PM", 100, 35, "Lab 2")
      )
    ),
    ExamSchedule(
      id = "exam_102",
      title = "CBSE Board Pre-Mock Exam",
      term = "Pre-Board",
      classGrade = "10",
      startDate = "10 Nov 2026",
      endDate = "20 Nov 2026",
      isPublished = true,
      subjects = listOf(
        ExamSubject("Advanced Mathematics", "10 Nov 2026", "09:00 AM - 12:00 PM", 100, 35, "Main Auditorium"),
        ExamSubject("Science & Lab Practical", "12 Nov 2026", "09:00 AM - 12:00 PM", 100, 35, "Science Wing"),
        ExamSubject("English Literature", "15 Nov 2026", "09:00 AM - 12:00 PM", 100, 35, "Main Auditorium")
      )
    )
  )

  val initialAuditLogs = listOf(
    AuditLogEntry(
      id = "aud_001",
      actorName = "Dr. Arthur Pendelton",
      actorRole = "Principal",
      actionType = "ROLL_CALL",
      actionSummary = "Morning Roll Call Verified",
      timestamp = "10 mins ago",
      details = "Class 10-A verified with 96.8% presence. 24 scholars marked present, 1 excused.",
      targetScholar = "Class 10-A",
      iconType = "attendance"
    ),
    AuditLogEntry(
      id = "aud_002",
      actorName = "Bursar Department",
      actorRole = "Accounts",
      actionType = "FEE_PAYMENT",
      actionSummary = "Tuition Installment Received",
      timestamp = "32 mins ago",
      details = "Received $2,450.00 via Stripe ACH for Scholar #REV-2022-1042 (Aarav Patel).",
      targetScholar = "Aarav Patel",
      iconType = "payment"
    ),
    AuditLogEntry(
      id = "aud_003",
      actorName = "Prof. Sunita Rao",
      actorRole = "HOD Mathematics",
      actionType = "GRADEBOOK",
      actionSummary = "Calculus Assessment Scores Published",
      timestamp = "1 hour ago",
      details = "Published Grade 10-A Term 2 Advanced Calculus midterm assessments. Median GPA: 3.82.",
      targetScholar = "Grade 10-A",
      iconType = "grade"
    ),
    AuditLogEntry(
      id = "aud_004",
      actorName = "Registrar Desk",
      actorRole = "Admissions",
      actionType = "ADMISSION",
      actionSummary = "New Scholar Enrolled",
      timestamp = "2 hours ago",
      details = "Enrolled Scholar Maya Lin (ID: REV-2026-1421) in Grade 11-Sci Honors Cohort.",
      targetScholar = "Maya Lin",
      iconType = "admission"
    ),
    AuditLogEntry(
      id = "aud_005",
      actorName = "Dean of Academics",
      actorRole = "Administration",
      actionType = "BROADCAST",
      actionSummary = "STEM Practicum Dispatch Sent",
      timestamp = "3 hours ago",
      details = "Broadcasted Robotics Lab schedule and safety guidelines to 142 parent credentials.",
      targetScholar = "All Cohorts",
      iconType = "broadcast"
    )
  )

  val initialInvoices = listOf(
    LedgerInvoice(
      id = "inv_842",
      invoiceNumber = "INV-2026-0842",
      studentId = "stu_1001",
      studentName = "Aarav Patel",
      cohort = "Grade 10-A",
      title = "Term 2 Tuition & STEM Lab Practicum",
      totalAmount = 450000L, // $4,500.00
      paidAmount = 305000L,  // $3,050.00
      dueDate = "28 Sep 2026",
      issueDate = "01 Sep 2026",
      status = FeeStatus.PARTIAL,
      paymentChannel = "Stripe ACH",
      description = "Core academic curriculum, Advanced Physics lab materials, and bus transit."
    ),
    LedgerInvoice(
      id = "inv_843",
      invoiceNumber = "INV-2026-0843",
      studentId = "stu_1002",
      studentName = "Ananya Sharma",
      cohort = "Grade 10-A",
      title = "Annual Comprehensive Scholar Dues",
      totalAmount = 520000L,
      paidAmount = 520000L,
      dueDate = "15 Sep 2026",
      issueDate = "01 Sep 2026",
      status = FeeStatus.PAID,
      paymentChannel = "Apple Pay",
      description = "Full annual academic ledger, AP examination vouchers, and campus activities."
    ),
    LedgerInvoice(
      id = "inv_844",
      invoiceNumber = "INV-2026-0844",
      studentId = "stu_1003",
      studentName = "Rohan Gupta",
      cohort = "Grade 10-B",
      title = "Term 2 Tuition & Athletics Subsidy",
      totalAmount = 380000L,
      paidAmount = 120000L,
      dueDate = "05 Sep 2026",
      issueDate = "15 Aug 2026",
      status = FeeStatus.OVERDUE,
      paymentChannel = "Wire Transfer",
      description = "Tuition dues overdue by 12 days. Automated late fee notification dispatched."
    ),
    LedgerInvoice(
      id = "inv_845",
      invoiceNumber = "INV-2026-0845",
      studentId = "stu_1004",
      studentName = "Priya Verma",
      cohort = "Grade 11-Sci",
      title = "Senior STEM Honors & Laboratory Kit",
      totalAmount = 480000L,
      paidAmount = 0L,
      dueDate = "30 Sep 2026",
      issueDate = "05 Sep 2026",
      status = FeeStatus.PENDING,
      paymentChannel = "Stripe ACH",
      description = "Robotics components, chemistry reagent safety fee, and term tuition."
    ),
    LedgerInvoice(
      id = "inv_846",
      invoiceNumber = "INV-2026-0846",
      studentId = "stu_1005",
      studentName = "Vikram Reddy",
      cohort = "Grade 12-Arts",
      title = "Senior Practicum & Graduation Dues",
      totalAmount = 340000L,
      paidAmount = 340000L,
      dueDate = "10 Sep 2026",
      issueDate = "01 Aug 2026",
      status = FeeStatus.PAID,
      paymentChannel = "Apple Pay",
      description = "Senior thesis review, arts studio access, and graduation ceremony credentials."
    )
  )

  val initialGradebookEntries = listOf(
    GradebookEntry(
      id = "grd_01",
      studentId = "stu_1001",
      studentName = "Aarav Patel",
      cohort = "Grade 10-A",
      assessmentTitle = "Mid-Term Differential Calculus",
      subject = "Mathematics",
      score = 94,
      maxScore = 100,
      letterGrade = "A",
      gpaPoint = 3.9,
      date = "Yesterday",
      instructorName = "Prof. Sunita Rao"
    ),
    GradebookEntry(
      id = "grd_02",
      studentId = "stu_1002",
      studentName = "Ananya Sharma",
      cohort = "Grade 10-A",
      assessmentTitle = "Quantum Physics Practicum",
      subject = "Physics",
      score = 98,
      maxScore = 100,
      letterGrade = "A+",
      gpaPoint = 4.0,
      date = "2 days ago",
      instructorName = "Dr. Elena Vance"
    ),
    GradebookEntry(
      id = "grd_03",
      studentId = "stu_1003",
      studentName = "Rohan Gupta",
      cohort = "Grade 10-B",
      assessmentTitle = "Organic Chemistry Synthesis",
      subject = "Chemistry",
      score = 86,
      maxScore = 100,
      letterGrade = "B+",
      gpaPoint = 3.4,
      date = "3 days ago",
      instructorName = "Dr. Alistair Finch"
    ),
    GradebookEntry(
      id = "grd_04",
      studentId = "stu_1004",
      studentName = "Priya Verma",
      cohort = "Grade 11-Sci",
      assessmentTitle = "World Literature Critical Essay",
      subject = "English",
      score = 92,
      maxScore = 100,
      letterGrade = "A",
      gpaPoint = 3.8,
      date = "4 days ago",
      instructorName = "Prof. Jonathan Sterling"
    ),
    GradebookEntry(
      id = "grd_05",
      studentId = "stu_1005",
      studentName = "Vikram Reddy",
      cohort = "Grade 12-Arts",
      assessmentTitle = "Macroeconomics Policy Analysis",
      subject = "Economics",
      score = 88,
      maxScore = 100,
      letterGrade = "B+",
      gpaPoint = 3.5,
      date = "5 days ago",
      instructorName = "Dr. Clara Oswald"
    )
  )
}

