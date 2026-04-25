export async function up(queryInterface) {
  await queryInterface.sequelize.query(
    "DELETE c FROM Comments c LEFT JOIN posts p ON c.postId = p.postId WHERE p.postId IS NULL",
  );
  await queryInterface.sequelize.query(
    "DELETE c FROM Comments c LEFT JOIN users u ON c.userId = u.userId WHERE u.userId IS NULL",
  );

  await queryInterface.addConstraint("Comments", {
    fields: ["postId"],
    type: "foreign key",
    name: "comments_post_id_fk",
    references: { table: "posts", field: "postId" },
    onDelete: "CASCADE",
    onUpdate: "CASCADE",
  });

  await queryInterface.addConstraint("Comments", {
    fields: ["userId"],
    type: "foreign key",
    name: "comments_user_id_fk",
    references: { table: "users", field: "userId" },
    onDelete: "CASCADE",
    onUpdate: "CASCADE",
  });
}

export async function down(queryInterface) {
  await queryInterface.removeConstraint("Comments", "comments_post_id_fk");
  await queryInterface.removeConstraint("Comments", "comments_user_id_fk");
}
