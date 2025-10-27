/*
 * Tic Tac Toe Game in Java (Swing GUI)
 * -----------------------------------
 * Features:
 *  - 2-player mode (Player X and Player O)
 *  - Simple 3x3 grid
 *  - Displays winner or draw message
 *  - Reset button to play again
 *
 * How to run:
 * 1. Save as TicTacToe.java
 * 2. Compile: javac TicTacToe.java
 * 3. Run: java TicTacToe
 */

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class TicTacToe extends JFrame implements ActionListener {
    private JButton[][] buttons = new JButton[3][3];
    private boolean xTurn = true;
    private JLabel statusLabel;

    public TicTacToe() {
        setTitle("Tic Tac Toe Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 450);
        setLayout(new BorderLayout());
        setLocationRelativeTo(null);

        JPanel board = new JPanel(new GridLayout(3, 3));
        Font font = new Font("Arial", Font.BOLD, 60);

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                buttons[i][j] = new JButton("");
                buttons[i][j].setFont(font);
                buttons[i][j].addActionListener(this);
                board.add(buttons[i][j]);
            }
        }

        JPanel bottomPanel = new JPanel(new BorderLayout());
        statusLabel = new JLabel("Player X's Turn", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Arial", Font.PLAIN, 20));

        JButton resetButton = new JButton("Reset");
        resetButton.addActionListener(e -> resetGame());

        bottomPanel.add(statusLabel, BorderLayout.CENTER);
        bottomPanel.add(resetButton, BorderLayout.EAST);

        add(board, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        JButton clicked = (JButton) e.getSource();
        if (!clicked.getText().equals("")) return; // ignore already clicked

        if (xTurn) {
            clicked.setText("X");
            statusLabel.setText("Player O's Turn");
        } else {
            clicked.setText("O");
            statusLabel.setText("Player X's Turn");
        }

        clicked.setEnabled(false);
        xTurn = !xTurn;

        String winner = checkWinner();
        if (winner != null) {
            if (winner.equals("Draw")) {
                JOptionPane.showMessageDialog(this, "It's a Draw!");
                statusLabel.setText("Draw");
            } else {
                JOptionPane.showMessageDialog(this, "Player " + winner + " Wins!");
                statusLabel.setText("Player " + winner + " Wins!");
            }
            disableAllButtons();
        }
    }

    private String checkWinner() {
        // Rows and Columns
        for (int i = 0; i < 3; i++) {
            if (!buttons[i][0].getText().equals("") &&
                buttons[i][0].getText().equals(buttons[i][1].getText()) &&
                buttons[i][1].getText().equals(buttons[i][2].getText())) {
                return buttons[i][0].getText();
            }
            if (!buttons[0][i].getText().equals("") &&
                buttons[0][i].getText().equals(buttons[1][i].getText()) &&
                buttons[1][i].getText().equals(buttons[2][i].getText())) {
                return buttons[0][i].getText();
            }
        }

        // Diagonals
        if (!buttons[0][0].getText().equals("") &&
            buttons[0][0].getText().equals(buttons[1][1].getText()) &&
            buttons[1][1].getText().equals(buttons[2][2].getText())) {
            return buttons[0][0].getText();
        }
        if (!buttons[0][2].getText().equals("") &&
            buttons[0][2].getText().equals(buttons[1][1].getText()) &&
            buttons[1][1].getText().equals(buttons[2][0].getText())) {
            return buttons[0][2].getText();
        }

        // Check for draw
        boolean full = true;
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (buttons[i][j].getText().equals("")) {
                    full = false;
                    break;
                }
            }
        }
        if (full) return "Draw";

        return null;
    }

    private void disableAllButtons() {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                buttons[i][j].setEnabled(false);
            }
        }
    }

    private void resetGame() {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                buttons[i][j].setText("");
                buttons[i][j].setEnabled(true);
            }
        }
        xTurn = true;
        statusLabel.setText("Player X's Turn");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(TicTacToe::new);
    }
}