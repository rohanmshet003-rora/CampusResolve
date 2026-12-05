package com.campusresolve;

import com.campusresolve.firebase.FirebaseAuthClient;
import com.campusresolve.firebase.FirestoreClient;
import com.campusresolve.firebase.FirestoreComplaintRepository;
import com.campusresolve.firebase.ImageCompressionService;
import com.campusresolve.service.AuthService;
import com.campusresolve.service.ComplaintService;
import com.campusresolve.service.PriorityClassifier;
import com.campusresolve.ui.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for CampusResolve – Smart Campus Complaint Management System.
 * Connects to Firebase Authentication and Cloud Firestore via Java REST APIs.
 */
public class App {
    public static void main(String[] args) {
        FirebaseAuthClient authClient = new FirebaseAuthClient();
        FirestoreClient firestoreClient = new FirestoreClient();
        FirestoreComplaintRepository firestoreRepo = new FirestoreComplaintRepository(
                firestoreClient, authClient, new ImageCompressionService());

        AuthService authService = new AuthService(authClient, firestoreClient, firestoreRepo);
        ComplaintService complaintService = new ComplaintService(firestoreRepo, new PriorityClassifier());

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Fallback to default Swing LookAndFeel
            }
            new LoginFrame(authService, complaintService).setVisible(true);
        });
    }
}
