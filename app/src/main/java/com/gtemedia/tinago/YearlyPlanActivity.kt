package com.gtemedia.tinago

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions

class YearlyPlanActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var textViewPlanStatus: TextView
    private lateinit var buttonRequestPlan: Button
    private var planListener: ListenerRegistration? = null

    private val TAG = "YearlyPlanActivity"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_yearly_plan)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        // Initialize UI elements
        textViewPlanStatus = findViewById(R.id.textViewPlanStatus)
        buttonRequestPlan = findViewById(R.id.buttonRequestPlan)

        buttonRequestPlan.setOnClickListener {
            requestYearlyPlan()
        }
    }

    override fun onStart() {
        super.onStart()
        if (auth.currentUser == null) {
            finish()
            return
        }
        listenForPlanStatus()
    }

    override fun onStop() {
        super.onStop()
        // Detach Firestore listener to prevent memory leaks
        planListener?.remove()
    }

    /**
     * Listens for the current user's plan document and keeps the screen up to date.
     */
    private fun listenForPlanStatus() {
        val userId = auth.currentUser?.uid ?: return
        planListener?.remove()

        planListener = db.collection(YearlyPlan.COLLECTION).document(userId)
            .addSnapshotListener { document, e ->
                if (e != null) {
                    Log.w(TAG, "Listen failed for plan status.", e)
                    Toast.makeText(this, "Error loading your plan: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                    return@addSnapshotListener
                }
                showPlan(document)
            }
    }

    private fun showPlan(document: DocumentSnapshot?) {
        textViewPlanStatus.text = YearlyPlan.label(document)

        val status = YearlyPlan.statusOf(document)
        buttonRequestPlan.isEnabled = status == YearlyPlan.Status.NONE || status == YearlyPlan.Status.EXPIRED
        buttonRequestPlan.text = when (status) {
            YearlyPlan.Status.ACTIVE -> "Plan active"
            YearlyPlan.Status.PENDING -> "Awaiting activation"
            YearlyPlan.Status.EXPIRED -> "Request renewal"
            YearlyPlan.Status.NONE -> "Request yearly plan"
        }
    }

    /**
     * Records a pending yearly plan request for the current user.
     * An authority activates it once the US$20 yearly payment is confirmed.
     */
    private fun requestYearlyPlan() {
        val user = auth.currentUser ?: return

        buttonRequestPlan.isEnabled = false

        val request = hashMapOf<String, Any>(
            "userId" to user.uid,
            "email" to (user.email ?: ""),
            "planType" to YearlyPlan.TYPE,
            "priceUsd" to YearlyPlan.PRICE_USD,
            "status" to YearlyPlan.STATUS_PENDING,
            "requestedAt" to FieldValue.serverTimestamp()
        )

        db.collection(YearlyPlan.COLLECTION).document(user.uid)
            .set(request, SetOptions.merge())
            .addOnSuccessListener {
                Toast.makeText(this, "Plan requested. It will activate once payment is confirmed.",
                    Toast.LENGTH_LONG).show()
                Log.d(TAG, "Yearly plan requested for user: ${user.uid}")
            }
            .addOnFailureListener { e ->
                buttonRequestPlan.isEnabled = true
                Toast.makeText(this, "Failed to request plan: ${e.message}", Toast.LENGTH_LONG).show()
                Log.e(TAG, "Error requesting yearly plan", e)
            }
    }
}
