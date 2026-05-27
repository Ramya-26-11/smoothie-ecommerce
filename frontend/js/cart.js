// Cart — persisted in localStorage, prices fetched from backend per user
const Cart = (() => {
  const KEY = 'sk_cart';

  function load() {
    try { return JSON.parse(localStorage.getItem(KEY)) || []; }
    catch { return []; }
  }

  function save(items) { localStorage.setItem(KEY, JSON.stringify(items)); }

  function getItems() { return load(); }

  function getCount() { return load().reduce((s, i) => s + i.quantity, 0); }

  function addItem(product, quantity = 1) {
    const items = load();
    const existing = items.find(i => i.productId === product.id);
    if (existing) {
      existing.quantity += quantity;
    } else {
      items.push({
        productId: product.id,
        name:      product.name,
        imageUrl:  product.imageUrl,
        basePrice: product.basePrice,
        quantity,
      });
    }
    save(items);
    updateCartBadge();
    toast(`${product.name} added to cart`);
  }

  function updateQuantity(productId, quantity) {
    const items = load();
    const item = items.find(i => i.productId === productId);
    if (!item) return;
    if (quantity <= 0) { removeItem(productId); return; }
    item.quantity = quantity;
    save(items);
    updateCartBadge();
  }

  function removeItem(productId) {
    save(load().filter(i => i.productId !== productId));
    updateCartBadge();
  }

  function clear() { localStorage.removeItem(KEY); updateCartBadge(); }

  function getTotal() {
    return load().reduce((s, i) => s + i.basePrice * i.quantity, 0);
  }

  return { getItems, getCount, addItem, updateQuantity, removeItem, clear, getTotal };
})();

function updateCartBadge() {
  const badge = document.querySelector('.cart-badge');
  if (badge) {
    const count = Cart.getCount();
    badge.textContent = count;
    badge.style.display = count ? 'flex' : 'none';
  }
}

function renderCartDrawer() {
  const body   = document.getElementById('cart-body');
  const total  = document.getElementById('cart-total');
  const items  = Cart.getItems();

  if (!body) return;

  if (items.length === 0) {
    body.innerHTML = '<div class="text-center" style="padding:40px 0"><p>Your cart is empty 🛒</p></div>';
    if (total) total.textContent = '₹0.00';
    return;
  }

  body.innerHTML = items.map(item => `
    <div class="cart-item">
      ${item.imageUrl
        ? `<img class="cart-item-img" src="${item.imageUrl}" alt="${item.name}">`
        : `<div class="cart-item-img" style="display:flex;align-items:center;justify-content:center;font-size:2rem">🥤</div>`}
      <div class="cart-item-info">
        <div style="font-weight:600;font-size:.9rem">${item.name}</div>
        <div style="color:var(--green-dark);font-weight:700">₹${(item.basePrice * item.quantity).toFixed(2)}</div>
        <div class="cart-item-qty">
          <button class="qty-btn" onclick="Cart.updateQuantity(${item.productId}, ${item.quantity - 1}); renderCartDrawer()">−</button>
          <span>${item.quantity}</span>
          <button class="qty-btn" onclick="Cart.updateQuantity(${item.productId}, ${item.quantity + 1}); renderCartDrawer()">+</button>
          <button class="qty-btn" style="background:#fce4ec;color:#c62828" onclick="Cart.removeItem(${item.productId}); renderCartDrawer()">🗑</button>
        </div>
      </div>
    </div>
  `).join('');

  if (total) total.textContent = '₹' + Cart.getTotal().toFixed(2);
}

function openCart() {
  document.getElementById('cart-drawer')?.classList.add('open');
  document.getElementById('cart-overlay')?.classList.add('show');
  renderCartDrawer();
}

function closeCart() {
  document.getElementById('cart-drawer')?.classList.remove('open');
  document.getElementById('cart-overlay')?.classList.remove('show');
}
