package com.gtemedia.tinago

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.Date

class PlanRequestsActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var recyclerViewPlanRequests: RecyclerView
    private lateinit var planRequestsAdapter: PlanRequestsAdapter
    private lateinit var textViewNoRequests: TextView
    private val requestsList = mutableListOf<PlanRequest>()
    private var requestsListener: ListenerRegistration? = null

    private val TAG = "PlanRequestsActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plan_requests)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Initialize UI elements
        textViewNoRequests = findViewById(R.id.textViewNoRequests)
        recyclerViewPlanRequests = findViewById(R.id.recyclerViewPlanRequests)

        // Set up RecyclerView
        recyclerViewPlanRequests.layoutManager = LinearLayoutManager(this)
        planRequestsAdapter = PlanRequestsAdapter(requestsList) { request -> activatePlan(request) }
        recyclerViewPlanRequests.adapter = planRequestsAdapter
    }

    override fun onStart() {
        super.onStart()
        val currentUser = auth.currentUser
        if (currentUser == null) {
            // Not logged in, redirect to main activity
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        } else {
            // Verify user type before showing plan requests
            db.collection("users").document(currentUser.uid).get()
                .addOnSuccessListener { document ->
                    if (document.getString("userType") == "authority") {
                        listenForPlanRequests()
                    } else {
                        Toast.makeText(this, "Access denied. You are not an authority.", Toast.LENGTH_LONG).show()
                        finish()
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Error fetching user type: ${e.localizedMessage}", e)
                    Toast.makeText(this, "Error verifying user role. Please re-login.", Toast.LENGTH_LONG).show()
                    finish()
                }
        }
    }

    override fun onStop() {
        super.onStop()
        // Detach Firestore listener to prevent memory leaks
        requestsListener?.remove()
    }

    /**
     * Listens for pending yearly plan requests in Firestore.
     */
    private fun listenForPlanRequests() {
        requestsListener?.remove()

        requestsListener = db.collection(YearlyPlan.COLLECTION)
            .whereEqualTo("status", YearlyPlan.STATUS_PENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w(TAG, "Listen failed for plan requests.", e)
                    Toast.makeText(this, "Error loading plan requests: ${e.localizedMessage}",
                        Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }

                if (snapshots != null) {
                    val updatedRequests = snapshots.documents.map { doc ->
                        PlanRequest(
                            userId = doc.getString("userId") ?: doc.id,
                            email = doc.getString("email") ?: "",
                            requestedAt = doc.getTimestamp("requestedAt")?.toDate()
                        )
                    }
                    planRequestsAdapter.updateData(updatedRequests)
                    textViewNoRequests.visibility =
                        if (updatedRequests.isEmpty()) View.VISIBLE else View.GONE
                    Log.d(TAG, "Pending plan requests updated: ${updatedRequests.size}")
                }
            }
    }

    /**
     * Activates the yearly plan for a user for the next 12 months.
     */
    private fun activatePlan(request: PlanRequest) {
        val activatedBy = auth.currentUser?.uid ?: return
        val expiresAt = Date(System.currentTimeMillis() + YEAR_MILLIS)

        db.collection(YearlyPlan.COLLECTION).document(request.userId)
            .update(
                mapOf(
                    "status" to YearlyPlan.STATUS_ACTIVE,
                    "activatedAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to Timestamp(expiresAt),
                    "activatedBy" to activatedBy
                )
            )
            .addOnSuccessListener {
                Toast.makeText(this,
                    "Plan activated until ${YearlyPlan.formatDate(expiresAt)}", Toast.LENGTH_LONG).show()
                Log.d(TAG, "Yearly plan activated for user: ${request.userId}")
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to activate plan: ${e.message}", Toast.LENGTH_LONG).show()
                Log.e(TAG, "Error activating yearly plan", e)
            }
    }

    companion object {
        private const val YEAR_MILLIS = 365L * 24 * 60 * 60 * 1000
    }
}
