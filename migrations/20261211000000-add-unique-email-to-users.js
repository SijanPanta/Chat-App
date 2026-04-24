export async function up(queryInterface) {
  await queryInterface.addIndex("users", ["email"], {
    unique: true,
    name: "users_email_unique",
  });
}

export async function down(queryInterface) {
  await queryInterface.removeIndex("users", "users_email_unique");
}
