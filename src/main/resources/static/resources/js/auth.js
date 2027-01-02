const password = document.getElementById("password");
const toggle = document.querySelector("[data-password-toggle]");

if (password && toggle) {
  toggle.addEventListener("click", () => {
    const showing = password.type === "text";
    password.type = showing ? "password" : "text";
    toggle.textContent = showing ? "Hiện" : "Ẩn";
    toggle.setAttribute("aria-pressed", String(!showing));
    toggle.setAttribute("aria-label", showing ? "Hiện mật khẩu" : "Ẩn mật khẩu");
  });
}
