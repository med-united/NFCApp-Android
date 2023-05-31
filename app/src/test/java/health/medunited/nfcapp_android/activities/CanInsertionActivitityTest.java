package health.medunited.nfcapp_android.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.MockitoJUnitRunner;
import health.medunited.nfcapp_android.R;

@RunWith(MockitoJUnitRunner.class)
public class CanInsertionActivityTest {
    @Mock
    private CanInsertionActivity activity;

    @Mock
    private EditText digit1, digit2, digit3, digit4, digit5, digit6;

    @Mock
    private Button continueButton, previousButton;

    @Before
    public void setUp() {
        Mockito.when(activity.findViewById(R.id.digit1)).thenReturn(digit1);
        Mockito.when(activity.findViewById(R.id.digit2)).thenReturn(digit2);
        Mockito.when(activity.findViewById(R.id.digit3)).thenReturn(digit3);
        Mockito.when(activity.findViewById(R.id.digit4)).thenReturn(digit4);
        Mockito.when(activity.findViewById(R.id.digit5)).thenReturn(digit5);
        Mockito.when(activity.findViewById(R.id.digit6)).thenReturn(digit6);
        Mockito.when(activity.findViewById(R.id.button5)).thenReturn(continueButton);
        Mockito.when(activity.findViewById(R.id.previous_button)).thenReturn(previousButton);
    }

    @Test
    public void onCreate_continueButtonDisabled() {
        // Set up
        Mockito.doCallRealMethod().when(activity).onCreate(Mockito.any(Bundle.class));
        Mockito.when(continueButton.isEnabled()).thenReturn(false);

        // Execute
        activity.onCreate(null);

        // Verify
        Mockito.verify(continueButton).setEnabled(false);
    }

    @Test
    public void onCreate_continueButtonEnabledOnClick() {
        // Set up
        Mockito.doCallRealMethod().when(activity).onCreate(Mockito.any(Bundle.class));
        Mockito.when(continueButton.isEnabled()).thenReturn(true);

        // Execute
        activity.onCreate(null);

        // Verify
        Mockito.verify(continueButton).setOnClickListener(Mockito.any());
    }

    @Test
    public void onCreate_previousButtonClick() {
        // Set up
        Mockito.doCallRealMethod().when(activity).onCreate(Mockito.any(Bundle.class));

        // Execute
        activity.onCreate(null);

        // Verify
        Mockito.verify(previousButton).setOnClickListener(Mockito.any());
    }

    @Test
    public void onCreate_continueButtonClicked_startsCardInsertionActivityWithDigits() {
        // Set up
        Mockito.doCallRealMethod().when(activity).onCreate(Mockito.any(Bundle.class));
        Mockito.when(digit1.getText().toString()).thenReturn("1");
        Mockito.when(digit2.getText().toString()).thenReturn("2");
        Mockito.when(digit3.getText().toString()).thenReturn("3");
        Mockito.when(digit4.getText().toString()).thenReturn("4");
        Mockito.when(digit5.getText().toString()).thenReturn("5");
        Mockito.when(digit6.getText().toString()).thenReturn("6");

        // Execute
        activity.onCreate(null);

        // Verify
        Intent expectedIntent = new Intent(activity, CardInsertionActivity.class);
        expectedIntent.putExtra("digit1", "1");
        expectedIntent.putExtra("digit2", "2");
        expectedIntent.putExtra("digit3", "3");
        expectedIntent.putExtra("digit4", "4");
        expectedIntent.putExtra("digit5", "5");
        expectedIntent.putExtra("digit6", "6");
        Mockito.verify(activity).startActivity(expectedIntent);
    }
}

