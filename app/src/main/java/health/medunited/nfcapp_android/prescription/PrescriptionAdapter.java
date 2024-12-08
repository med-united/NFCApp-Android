package health.medunited.nfcapp_android.prescription;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import health.medunited.nfcapp_android.R;

public class PrescriptionAdapter extends RecyclerView.Adapter<PrescriptionAdapter.PrescriptionViewHolder> {

    private final List<Prescription> prescriptions;
    private final OnItemClickListener listener;

    public PrescriptionAdapter(List<Prescription> prescriptions, OnItemClickListener listener) {
        this.prescriptions = prescriptions;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PrescriptionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_prescription_card, parent, false);
        return new PrescriptionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PrescriptionViewHolder holder, int position) {
        Prescription prescription = prescriptions.get(position);
        holder.bind(prescription, listener);
    }

    @Override
    public int getItemCount() {
        return prescriptions.size();
    }

    public interface OnItemClickListener {
        void onItemClick(Prescription prescription);
    }

    static class PrescriptionViewHolder extends RecyclerView.ViewHolder {
        TextView medicationNameTextView;
        TextView medicationCodeTextView;
        TextView quantityTextView;
        CheckBox checkmarkImageView;

        PrescriptionViewHolder(@NonNull View itemView) {
            super(itemView);
            medicationNameTextView = itemView.findViewById(R.id.medicationName);
            medicationCodeTextView = itemView.findViewById(R.id.medicationDetail);
            quantityTextView = itemView.findViewById(R.id.quantity);
            checkmarkImageView = itemView.findViewById(R.id.checkBox);
            // Bind more views as needed
        }

        void bind(Prescription prescription, OnItemClickListener listener) {
            // String medicationCode = prescription.getMedicationCode();
            medicationNameTextView.setText(
                    switch (prescription.getPrescriptionType()) {
                        case PZN, FREETEXT, INGREDIENT -> prescription.getMedicationName();
                        case COMPOUNDING -> "Rezeptur";
                        case UNKNOWN -> "";
                    });
            medicationCodeTextView.setText(
                    switch (prescription.getPrescriptionType()) {
                        case PZN -> "PZN: " + prescription.getMedicationCode();
                        case FREETEXT, INGREDIENT, COMPOUNDING, UNKNOWN -> "";
                    });
            quantityTextView.setText("x" + prescription.getQuantity());
            updateSelectedPrescriptionsBorders(prescription.isSelected());
            updateCheckmark(prescription.isSelected());

            itemView.setOnClickListener(v -> {
                prescription.setSelected(!prescription.isSelected());
                updateSelectedPrescriptionsBorders(prescription.isSelected());
                updateCheckmark(prescription.isSelected());
                if (listener != null) {
                    listener.onItemClick(prescription);
                }
            });
        }

        void updateSelectedPrescriptionsBorders(boolean isSelected) {
            if (isSelected) {
                medicationNameTextView.setTextColor(Color.parseColor("#000000"));
                medicationCodeTextView.setTextColor(Color.parseColor("#000000"));
            } else {
                medicationNameTextView.setTextColor(Color.parseColor("#111111"));
                medicationCodeTextView.setTextColor(Color.parseColor("#111111"));
            }
        }

        void updateCheckmark(boolean isSelected) {
            checkmarkImageView.setChecked(isSelected);
        }
    }

}
