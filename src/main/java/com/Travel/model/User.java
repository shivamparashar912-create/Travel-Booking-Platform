package com.Travel.model;

/**
 * Represents a registered user account in the Travel Booking Platform.
 */
public class User {

    private int id;
    private String name;
    private String email;
    private String password;
    private String role;

    /**
     * Creates an empty {@link User} instance.
     */
    public User() {
    }

    /**
     * Creates a {@link User} with all core attributes.
     *
     * @param id       unique database identifier
     * @param name     display name of the user
     * @param email    unique email address
     * @param password user credential
     * @param role     user role ({@code admin}, {@code agent}, or {@code traveler})
     */
    public User(int id, String name, String email, String password, String role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    /**
     * Creates a new unsaved {@link User} without an assigned database ID.
     *
     * @param name     display name of the user
     * @param email    unique email address
     * @param password user credential
     * @param role     user role ({@code admin}, {@code agent}, or {@code traveler})
     */
    public User(String name, String email, String password, String role) {
        this(0, name, email, password, role);
    }

    /**
     * Returns the user's database ID.
     *
     * @return user ID
     */
    public int getId() {
        return id;
    }

    /**
     * Sets the user's database ID.
     *
     * @param id user ID
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Returns the user's display name.
     *
     * @return user name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the user's display name.
     *
     * @param name user name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Returns the user's email address.
     *
     * @return email address
     */
    public String getEmail() {
        return email;
    }

    /**
     * Sets the user's email address.
     *
     * @param email email address
     */
    public void setEmail(String email) {
        this.email = email;
    }

    /**
     * Returns the stored password credential.
     *
     * @return password string
     */
    public String getPassword() {
        return password;
    }

    /**
     * Sets the stored password credential.
     *
     * @param password password string
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * Returns the user's role.
     *
     * @return role name
     */
    public String getRole() {
        return role;
    }

    /**
     * Sets the user's role.
     *
     * @param role role name
     */
    public void setRole(String role) {
        this.role = role;
    }
}
