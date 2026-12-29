/**
 * Types of the storefront API (ecom-contracts/api/shop-bff.yaml).
 */

export interface SessionUser {
  authenticated: boolean;
  userId?: string;
  email?: string;
  displayName?: string;
  roles: string[];
}

export interface CategoryNode {
  id: string;
  name: string;
  slug: string;
  sortOrder: number;
  children: CategoryNode[];
}

export interface ProductCard {
  productId: string;
  title: string;
  subtitle?: string;
  categoryId: string;
  categoryName: string;
  mainImageUrl?: string;
  minPriceCents: number;
  maxPriceCents: number;
  currency: string;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ProductImage {
  imageId: string;
  productId: string;
  skuId?: string;
  role: string;
  url: string;
  thumbnailUrl: string;
  originalUrl: string;
  contentType: string;
  width?: number;
  height?: number;
  sizeBytes?: number;
  sortOrder: number;
}

export interface SkuView {
  skuId: string;
  skuCode: string;
  specs: Record<string, string>;
  status: string;
  priceCents: number | null;
  currency: string;
  availableQty: number;
  inStock: boolean;
}

export interface ProductDetailView {
  productId: string;
  title: string;
  subtitle?: string;
  description?: string;
  categoryId: string;
  categoryName: string;
  images: ProductImage[];
  skus: SkuView[];
  minPriceCents?: number;
  maxPriceCents?: number;
  currency: string;
}

export interface CartLineView {
  skuId: string;
  quantity: number;
  productId: string;
  productTitle: string;
  skuCode: string;
  specs: Record<string, string>;
  imageUrl?: string;
  unitPriceCents: number | null;
  lineTotalCents: number;
  lineDiscountCents: number;
  linePayableCents: number;
  availableQty: number;
  inStock: boolean;
  purchasable: boolean;
}

export interface AppliedPromotion {
  promotionId: string;
  name: string;
  type: string;
  discountCents: number;
}

export interface AppliedCoupon {
  code: string;
  discountCents: number;
}

export interface CartView {
  items: CartLineView[];
  itemCount: number;
  subtotalCents: number;
  promotionDiscountCents: number;
  couponDiscountCents: number;
  discountTotalCents: number;
  payableCents: number;
  currency: string;
  appliedPromotion?: AppliedPromotion;
  appliedCoupon?: AppliedCoupon;
}

export interface Address {
  id: string;
  recipientName: string;
  phone: string;
  province: string;
  city: string;
  district: string;
  detail: string;
  postalCode?: string;
  isDefault?: boolean;
  createdAt: string;
}

export interface AddressRequest {
  recipientName: string;
  phone: string;
  province: string;
  city: string;
  district: string;
  detail: string;
  postalCode?: string;
  isDefault?: boolean;
}

export interface UserCoupon {
  id: string;
  templateId: string;
  code: string;
  name: string;
  type: string;
  thresholdCents?: number;
  discountCents?: number;
  discountPercent?: number;
  userId: string;
  status: string;
  orderId?: string;
  claimedAt: string;
  reservedAt?: string;
  usedAt?: string;
  expiresAt: string;
}

export interface CheckoutView {
  cart: CartView;
  addresses: Address[];
  defaultAddressId?: string;
  coupons: UserCoupon[];
}

export interface OrderItem {
  skuId: string;
  productId: string;
  productTitle: string;
  skuCode: string;
  specs?: Record<string, string>;
  imageUrl?: string;
  unitPriceCents: number;
  quantity: number;
  lineDiscountCents: number;
  linePayableCents: number;
}

export interface OrderStatusHistory {
  fromStatus?: string;
  toStatus: string;
  reason?: string;
  createdAt: string;
}

export interface PaymentView {
  paymentId: string;
  orderId: string;
  userId: string;
  amountCents: number;
  currency: string;
  method: string;
  status: string;
  attemptNo: number;
  cashierPath: string;
  expiresAt: string;
  completedAt?: string;
  createdAt: string;
  cashierUrl: string;
}

export interface Shipment {
  shipmentId: string;
  orderId: string;
  userId: string;
  status: string;
  carrier?: string;
  trackingNo?: string;
  address: {
    recipientName: string;
    phone: string;
    province: string;
    city: string;
    district: string;
    detail: string;
    postalCode?: string;
  };
  items: {
    skuId: string;
    productTitle: string;
    skuCode: string;
    imageUrl?: string;
    quantity: number;
  }[];
  dispatchedAt?: string;
  deliveredAt?: string;
  createdAt: string;
  updatedAt?: string;
}

export interface OrderSummary {
  orderId: string;
  orderNo: string;
  userId: string;
  status: string;
  items: OrderItem[];
  itemsTotalCents: number;
  promotionDiscountCents: number;
  couponDiscountCents: number;
  discountTotalCents: number;
  payableCents: number;
  currency: string;
  couponCode?: string;
  expiresAt?: string;
  createdAt: string;
}

export interface OrderDetail extends OrderSummary {
  paymentId?: string;
  shippingAddress: {
    recipientName: string;
    phone: string;
    province: string;
    city: string;
    district: string;
    detail: string;
    postalCode?: string;
  };
  remark?: string;
  cancelReason?: string;
  paidAt?: string;
  shippedAt?: string;
  completedAt?: string;
  cancelledAt?: string;
  refundedAt?: string;
  updatedAt: string;
  statusHistory: OrderStatusHistory[];
  payment: PaymentView | null;
  shipment: Shipment | null;
}

export interface HomeView {
  categories: CategoryNode[];
  featuredProducts: ProductCard[];
}

export interface UserProfile {
  userId: string;
  email: string;
  displayName: string;
  phone?: string;
  status: string;
  createdAt: string;
}

export interface Notification {
  notificationId: string;
  userId: string;
  type: string;
  title: string;
  body: string;
  payload?: Record<string, unknown>;
  readAt?: string;
  createdAt: string;
}

export interface UnreadCount {
  count: number;
}

export interface Problem {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  code?: string;
  traceId?: string;
  errors?: { field?: string; message?: string }[];
}
