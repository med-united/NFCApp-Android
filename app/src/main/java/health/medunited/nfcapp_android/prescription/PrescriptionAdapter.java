package health.medunited.nfcapp_android.prescription;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import health.medunited.nfcapp_android.R;

public class PrescriptionAdapter extends RecyclerView.Adapter {

    private List<Prescription> prescriptions;

    public PrescriptionAdapter(List<Prescription> prescriptions) {
        this.prescriptions = prescriptions;
    }

    @NonNull
    @Override
    public PrescriptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_prescription_card, parent, false);
        return new PrescriptionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Prescription prescription = prescriptions.get(position);
        ((PrescriptionViewHolder)holder).prescriptionIdTextView.setText(prescription.getPrescriptionId());
        ((PrescriptionViewHolder)holder).fullUrlTextView.setText(prescription.getFullUrl());
        ((PrescriptionViewHolder)holder).authoredOnTextView.setText(prescription.getAuthoredOn());
        // Bind more data as needed
    }

    @Override
    public int getItemCount() {
        return prescriptions.size();
    }

    static class PrescriptionViewHolder extends RecyclerView.ViewHolder {
        TextView prescriptionIdTextView;
        TextView fullUrlTextView;
        TextView authoredOnTextView;

        PrescriptionViewHolder(@NonNull View itemView) {
            super(itemView);
            prescriptionIdTextView = itemView.findViewById(R.id.prescriptionIdTextView);
            fullUrlTextView = itemView.findViewById(R.id.fullUrlTextView);
            authoredOnTextView = itemView.findViewById(R.id.authoredOnTextView);
            // Bind more views as needed
        }
    }
}
