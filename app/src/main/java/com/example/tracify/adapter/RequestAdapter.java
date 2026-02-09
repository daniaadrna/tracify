package com.example.tracify.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.tracify.R;
import com.example.tracify.model.FriendRequest;

import java.util.List;

public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.ViewHolder> {
    private List<FriendRequest> requests;
    private OnRequestActionListener listener;

    public interface OnRequestActionListener {
        void onAccept(FriendRequest request);
        void onDecline(FriendRequest request);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public TextView senderEmailTextView;
        public Button acceptButton, declineButton;

        public ViewHolder(View view) {
            super(view);
            senderEmailTextView = view.findViewById(R.id.senderEmailTextView);
            acceptButton = view.findViewById(R.id.acceptButton);
            declineButton = view.findViewById(R.id.declineButton);
        }
    }

    public RequestAdapter(List<FriendRequest> requests, OnRequestActionListener listener) {
        this.requests = requests;
        this.listener = listener;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_request, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        FriendRequest request = requests.get(position);
        holder.senderEmailTextView.setText(request.getSenderEmail());

        holder.acceptButton.setOnClickListener(v -> listener.onAccept(request));
        holder.declineButton.setOnClickListener(v -> listener.onDecline(request));
    }

    @Override
    public int getItemCount() {
        return requests.size();
    }
}
