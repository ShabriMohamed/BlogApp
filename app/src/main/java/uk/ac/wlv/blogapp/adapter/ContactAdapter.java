package uk.ac.wlv.blogapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import uk.ac.wlv.blogapp.R;
import uk.ac.wlv.blogapp.data.model.Contact;

public class ContactAdapter extends RecyclerView.Adapter<ContactAdapter.ContactViewHolder> {
    private List<Contact> contacts;
    private OnContactClickListener listener;

    public interface OnContactClickListener {
        void onContactClick(Contact contact);
    }

    public ContactAdapter(List<Contact> contacts, OnContactClickListener listener) {
        this.contacts = contacts;
        this.listener = listener;
    }

    public void updateContacts(List<Contact> newContacts) {
        this.contacts = newContacts;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ContactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View itemView = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_contact, parent, false);
        return new ContactViewHolder(itemView);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactViewHolder holder, int position) {
        Contact currentContact = contacts.get(position);
        holder.tvName.setText(currentContact.getName());

        String contactInfo = "";
        if (currentContact.getPhoneNumber() != null && !currentContact.getPhoneNumber().isEmpty()) {
            contactInfo += currentContact.getPhoneNumber();
        }

        if (currentContact.getEmail() != null && !currentContact.getEmail().isEmpty()) {
            if (!contactInfo.isEmpty()) {
                contactInfo += " • ";
            }
            contactInfo += currentContact.getEmail();
        }

        holder.tvContactInfo.setText(contactInfo);
    }

    @Override
    public int getItemCount() {
        return contacts.size();
    }

    class ContactViewHolder extends RecyclerView.ViewHolder {
        private TextView tvName;
        private TextView tvContactInfo;

        public ContactViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvName);
            tvContactInfo = itemView.findViewById(R.id.tvContactInfo);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    listener.onContactClick(contacts.get(position));
                }
            });
        }
    }
}
