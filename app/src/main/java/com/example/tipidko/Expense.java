package com.example.tipidko;

public class Expense {
    private String id;
    private String category;
    private float amount;
    private String note;
    private long timestamp;

    public Expense() {}

    public Expense(String id, String category, float amount, String note, long timestamp) {
        this.id = id;
        this.category = category;
        this.amount = amount;
        this.note = note;
        this.timestamp = timestamp;
    }

    public String getId() { return id; }
    public String getCategory() { return category; }
    public float getAmount() { return amount; }
    public String getNote() { return note; }
    public long getTimestamp() { return timestamp; }

    public void setId(String id) { this.id = id; }
    public void setCategory(String category) { this.category = category; }
    public void setAmount(float amount) { this.amount = amount; }
    public void setNote(String note) { this.note = note; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    @Override
    public String toString() {
        return category + " - ₱" + amount + (note.isEmpty() ? "" : " (" + note + ")");
    }
}
