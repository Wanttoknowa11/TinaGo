package com.gtemedia.tinago

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Locale

class PlanRequestsAdapter(
    private val requests: MutableList<PlanRequest>,
    private val onActivate: (PlanRequest) -> Unit
) : RecyclerView.Adapter<PlanRequestsAdapter.PlanRequestViewHolder>() {

    class PlanRequestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val textViewEmail: TextView = itemView.findViewById(R.id.textViewPlanRequestEmail)
        val textViewRequested: TextView = itemView.findViewById(R.id.textViewPlanRequestDate)
        val buttonActivate: Button = itemView.findViewById(R.id.buttonActivatePlan)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlanRequestViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_plan_request, parent, false)
        return PlanRequestViewHolder(view)
    }

    override fun onBindViewHolder(holder: PlanRequestViewHolder, position: Int) {
        val request = requests[position]
        holder.textViewEmail.text = request.email.ifBlank { request.userId }

        val formattedDate = request.requestedAt?.let {
            SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(it)
        } ?: "N/A"
        holder.textViewRequested.text = "Requested: $formattedDate"

        holder.buttonActivate.setOnClickListener {
            onActivate(request)
        }
    }

    override fun getItemCount(): Int = requests.size

    /**
     * Updates the list of pending requests and notifies the RecyclerView of the change.
     */
    fun updateData(newRequests: List<PlanRequest>) {
        requests.clear()
        requests.addAll(newRequests)
        notifyDataSetChanged()
    }
}
