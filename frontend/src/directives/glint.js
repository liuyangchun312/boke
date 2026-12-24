// Only the local reflection moves. Touch scrolling and keyboard navigation stay still.
function highlight(event) {
  if (event.pointerType !== 'mouse' || window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  const surface = event.currentTarget
  const { left, top } = surface.getBoundingClientRect()
  surface.style.setProperty('--glint-x', `${event.clientX - left}px`)
  surface.style.setProperty('--glint-y', `${event.clientY - top}px`)
}

export const glint = {
  mounted(element) {
    element.classList.add('reflective')
    element.addEventListener('pointermove', highlight, { passive: true })
  },
  beforeUnmount(element) {
    element.removeEventListener('pointermove', highlight)
  }
}
