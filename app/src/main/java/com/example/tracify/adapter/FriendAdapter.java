package com.example.tracify.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.tracify.R;
import com.example.tracify.model.Friend;

import java.util.List;

public class FriendAdapter extends RecyclerView.Adapter<FriendAdapter.ViewHolder> {
    private List<Friend> friends;
    private OnFriendActionListener listener;

    public interface OnFriendActionListener {
        void onRequestClick(Friend friend);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public TextView emailTextView;
        public Button actionButton;

        public ViewHolder(View view) {
            super(view);
            emailTextView = view.findViewById(R.id.emailTextView);
            actionButton = view.findViewById(R.id.actionButton);
        }
    }

    public FriendAdapter(List<Friend> friends, OnFriendActionListener listener) {
        this.friends = friends;
        this.listener = listener;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_friend, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        Friend friend = friends.get(position);
        if (friend == null) return;

        // Safe null handling for email
        holder.emailTextView.setText(friend.getEmail() != null ? friend.getEmail() : "Unknown");

        // Safe null handling for status
        String status = friend.getStatus();
        if (status == null) {
            holder.actionButton.setVisibility(View.GONE);
            return;
        }

        // Compare status safely
        if ("friend".equals(status)) {  // This is null-safe
            holder.actionButton.setVisibility(View.GONE);
        } else {
            holder.actionButton.setText("Request");
            holder.actionButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onRequestClick(friend);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return friends.size();
    }
}