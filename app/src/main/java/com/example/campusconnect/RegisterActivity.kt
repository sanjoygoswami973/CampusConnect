package com.example.campusconnect

import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // 🔹 Firebase init
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // 🔹 UI references
        val name = findViewById<EditText>(R.id.name)
        val email = findViewById<EditText>(R.id.email)
        val password = findViewById<EditText>(R.id.password)
        val mobile = findViewById<EditText>(R.id.mobile)
        val mobileHelper = findViewById<TextView>(R.id.mobileHelper)

        // 🔥 LIMIT INPUT TO 11 DIGITS (Max length for Bangladeshi numbers)
        mobile.filters = arrayOf(InputFilter.LengthFilter(11))

        // 🔥 SHOW HELPER ON FOCUS
        mobile.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                mobileHelper.visibility = View.VISIBLE
            } else {
                mobileHelper.visibility = View.GONE
            }
        }

        val courseSpinner = findViewById<Spinner>(R.id.courseSpinner)
        val deptSpinner = findViewById<Spinner>(R.id.deptSpinner)
        val semesterSpinner = findViewById<Spinner>(R.id.semesterSpinner)

        val registerBtn = findViewById<Button>(R.id.registerBtn)
        val goLogin = findViewById<TextView>(R.id.goLogin)

        // 🔁 Go to login
        goLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        // 🔽 Spinner Data
        val courses = arrayOf("Select Course", "B.Tech", "BCA", "MCA", "MBA")
        val departments = arrayOf("Select Department", "CSE", "ECE", "ME", "CE", "EE")
        val semesters = arrayOf("Select Semester", "1", "2", "3", "4", "5", "6", "7", "8")

        // 🔽 Adapters
        courseSpinner.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, courses)

        deptSpinner.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, departments)

        semesterSpinner.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, semesters)

        // 🔐 Register logic
        registerBtn.setOnClickListener {

            val userName = name.text.toString().trim()
            val userEmail = email.text.toString().trim()
            val userPassword = password.text.toString().trim()
            val userMobile = mobile.text.toString().trim()

            val selectedCourse = courseSpinner.selectedItem.toString()
            val selectedDept = deptSpinner.selectedItem.toString()
            val selectedSem = semesterSpinner.selectedItem.toString()

            // ✅ Validation
            if (userName.isEmpty() || userEmail.isEmpty() || userPassword.isEmpty()
                || userMobile.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 🔥 MOBILE VALIDATION (10 or 11 digits)
            if (userMobile.length !in 10..11) {
                mobile.error = "Enter 10–11 digit mobile number (India: 10, Bangladesh: 11)"
                Toast.makeText(this, "Invalid Mobile Number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedCourse == "Select Course" ||
                selectedDept == "Select Department" ||
                selectedSem == "Select Semester") {
                Toast.makeText(this, "Please select all dropdown fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!userEmail.contains("@")) {
                Toast.makeText(this, "Invalid email", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (userPassword.length < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 🔥 Firebase Auth create
            auth.createUserWithEmailAndPassword(userEmail, userPassword)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val uid = auth.currentUser!!.uid
                        val userMap = hashMapOf(
                            "name" to userName,
                            "email" to userEmail,
                            "mobile" to userMobile,
                            "course" to selectedCourse,
                            "department" to selectedDept,
                            "semester" to selectedSem,
                            "role" to "user"
                        )

                        // 🔥 Save to Firestore
                        db.collection("users")
                            .document(uid)
                            .set(userMap)
                            .addOnSuccessListener {
                                Toast.makeText(this, "Registration Successful", Toast.LENGTH_SHORT).show()
                                startActivity(Intent(this, LoginActivity::class.java))
                                finish()
                            }
                            .addOnFailureListener {
                                Toast.makeText(this, "Database Error", Toast.LENGTH_SHORT).show()
                            }
                    } else {
                        Toast.makeText(this, "Error: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
}
