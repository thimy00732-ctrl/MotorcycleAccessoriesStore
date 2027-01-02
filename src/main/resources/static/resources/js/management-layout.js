const shell = document.querySelector("[data-management-shell]");
const toggle = document.querySelector("[data-sidebar-toggle]");
const currentPath = window.location.pathname;
const matchingLinks = [...document.querySelectorAll(".navigation-link")]
  .filter((link) => link.dataset.activePath === currentPath
    || (link.dataset.activePrefix && currentPath.startsWith(link.dataset.activePrefix)));
matchingLinks.sort((left, right) => {
  const leftPath = left.dataset.activePath || left.dataset.activePrefix;
  const rightPath = right.dataset.activePath || right.dataset.activePrefix;
  return rightPath.length - leftPath.length;
});
if (matchingLinks.length > 0) matchingLinks[0].classList.add("is-active");

if (shell && toggle) {
  const mobile = window.matchMedia("(max-width: 860px)").matches;
  toggle.setAttribute("aria-expanded", String(!mobile && !shell.classList.contains("sidebar-collapsed")));
  toggle.addEventListener("click", () => {
    if (window.matchMedia("(max-width: 860px)").matches) {
      const expanded = shell.classList.toggle("sidebar-open");
      toggle.setAttribute("aria-expanded", String(expanded));
      return;
    }

    const collapsed = shell.classList.toggle("sidebar-collapsed");
    toggle.setAttribute("aria-expanded", String(!collapsed));
  });
}
