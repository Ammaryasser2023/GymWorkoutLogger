// Agentic Support: Chat Messages Adapter
package com.example.gymworkoutlogger.ui.assistant

import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.gymworkoutlogger.R
import com.example.gymworkoutlogger.databinding.ItemChatMessageBinding

class ChatAdapter : ListAdapter<ChatMessage, ChatAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemChatMessageBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemChatMessageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(message: ChatMessage) {
            val context = binding.root.context
            val density = context.resources.displayMetrics.density
            val bigMargin = (56 * density).toInt()
            val smallMargin = (24 * density).toInt()

            val params = binding.cardBubble.layoutParams as FrameLayout.LayoutParams
            binding.tvMessage.text = message.text

            when (message.role) {
                ChatRole.USER -> {
                    params.gravity = Gravity.END
                    params.marginStart = bigMargin
                    params.marginEnd = 0
                    binding.cardBubble.setCardBackgroundColor(ContextCompat.getColor(context, R.color.purple_500))
                    binding.cardBubble.strokeWidth = 0
                    binding.cardBubble.cardElevation = 2 * density
                    binding.tvMessage.setTextColor(Color.WHITE)
                    binding.tvMessage.setTypeface(null, Typeface.NORMAL)
                }
                ChatRole.ASSISTANT -> {
                    params.gravity = Gravity.START
                    params.marginStart = 0
                    params.marginEnd = bigMargin
                    binding.cardBubble.setCardBackgroundColor(ContextCompat.getColor(context, R.color.light_lavender))
                    binding.cardBubble.strokeWidth = 0
                    binding.cardBubble.cardElevation = 2 * density
                    binding.tvMessage.setTextColor(Color.BLACK)
                    binding.tvMessage.setTypeface(null, Typeface.NORMAL)
                }
                ChatRole.ACTION -> {
                    params.gravity = Gravity.CENTER_HORIZONTAL
                    params.marginStart = smallMargin
                    params.marginEnd = smallMargin
                    binding.cardBubble.setCardBackgroundColor(Color.TRANSPARENT)
                    binding.cardBubble.strokeWidth = (1 * density).toInt()
                    binding.cardBubble.strokeColor = ContextCompat.getColor(context, R.color.purple_500)
                    binding.cardBubble.cardElevation = 0f
                    binding.tvMessage.setTextColor(ContextCompat.getColor(context, R.color.purple_500))
                    binding.tvMessage.setTypeface(null, Typeface.ITALIC)
                }
            }
            binding.cardBubble.layoutParams = params
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<ChatMessage>() {
        override fun areItemsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean =
            oldItem == newItem
    }
}
