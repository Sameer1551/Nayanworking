import { useState } from 'react';
import { Clock, Gift, Tag } from 'lucide-react';
import { Link } from 'react-router-dom';

interface Offer {
  id: string;
  title: string;
  description: string;
  discount: number;
  code: string;
  expiresAt: string;
  minPurchase: number;
  categoryPath?: string;
  categoryLabel?: string;
  image: string;
}

const formatPrice = (value: number) => `Rs. ${value.toLocaleString()}`;

export default function OffersPage() {
  const [copiedCode, setCopiedCode] = useState<string | null>(null);

  const offers: Offer[] = [
    {
      id: '1',
      title: 'Summer Collection - 30% Off',
      description: 'Get flat 30% discount on all summer sunglasses.',
      discount: 30,
      code: 'SUMMER30',
      expiresAt: '2026-05-31',
      minPurchase: 1000,
      categoryPath: '/products/search?category=sunglasses',
      categoryLabel: 'Sunglasses',
      image:
        'https://images.pexels.com/photos/2522665/pexels-photo-2522665.jpeg?auto=compress&cs=tinysrgb&w=600',
    },
    {
      id: '2',
      title: 'Spectacles Bundle Deal',
      description: 'Buy 2 pairs and unlock extra savings on the second pair.',
      discount: 20,
      code: 'SAVE10',
      expiresAt: '2026-04-30',
      minPurchase: 3000,
      categoryPath: '/products/search?category=spectacles',
      categoryLabel: 'Spectacles',
      image:
        'https://images.pexels.com/photos/2608849/pexels-photo-2608849.jpeg?auto=compress&cs=tinysrgb&w=600',
    },
    {
      id: '3',
      title: 'Contact Lens Starter Pack',
      description: 'First-time buyers get savings plus lens-care guidance.',
      discount: 25,
      code: 'NEWLENS25',
      expiresAt: '2026-06-15',
      minPurchase: 1500,
      categoryPath: '/products/search?category=contact-lenses',
      categoryLabel: 'Contact Lenses',
      image:
        'https://images.pexels.com/photos/3962286/pexels-photo-3962286.jpeg?auto=compress&cs=tinysrgb&w=600',
    },
    {
      id: '4',
      title: 'Premium Frame Collection',
      description: 'Luxury frames at a special price for a limited time.',
      discount: 15,
      code: 'PREMIUM15',
      expiresAt: '2026-04-20',
      minPurchase: 4000,
      categoryPath: '/products/search?category=frames',
      categoryLabel: 'Frames',
      image:
        'https://images.pexels.com/photos/1152359/pexels-photo-1152359.jpeg?auto=compress&cs=tinysrgb&w=600',
    },
  ];

  const handleCopyCode = async (code: string) => {
    try {
      await navigator.clipboard.writeText(code);
      setCopiedCode(code);
      window.setTimeout(() => setCopiedCode(null), 2000);
    } catch (error) {
      console.warn('Unable to copy coupon code', error);
    }
  };

  const isExpired = (expiresAt: string) => new Date(expiresAt) < new Date();

  return (
    <div className="min-h-screen bg-gray-50 px-4 py-12 sm:px-6 lg:px-8">
      <div className="w-full">
        <div className="mb-12 text-center">
          <h1 className="mb-4 text-4xl font-bold text-gray-900">Special Offers</h1>
          <p className="text-lg text-gray-600">
            Browse our exclusive deals and save on premium eyewear.
          </p>
        </div>

        <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
          {offers.map((offer) => {
            const expired = isExpired(offer.expiresAt);
            const daysLeft = Math.ceil(
              (new Date(offer.expiresAt).getTime() - new Date().getTime()) /
                (1000 * 60 * 60 * 24),
            );

            return (
              <div
                key={offer.id}
                className={`overflow-hidden rounded-lg shadow-sm transition hover:shadow-md ${
                  expired ? 'bg-gray-200 opacity-60' : 'bg-white'
                }`}
              >
                <div className="relative h-48 overflow-hidden bg-gray-200">
                  <img src={offer.image} alt={offer.title} className="h-full w-full object-cover" />
                  <div className="absolute right-4 top-4 flex items-center gap-2 rounded-lg bg-red-600 px-4 py-2 font-bold text-white">
                    <Tag size={18} />
                    {offer.discount}% OFF
                  </div>
                </div>

                <div className="p-6">
                  {offer.categoryLabel ? (
                    <p className="mb-2 text-xs uppercase tracking-wider text-gray-500">
                      {offer.categoryLabel}
                    </p>
                  ) : null}

                  <h3 className="mb-2 text-lg font-semibold text-gray-900">{offer.title}</h3>
                  <p className="mb-4 text-sm text-gray-600">{offer.description}</p>

                  <div className="mb-4 space-y-3 border-b border-gray-200 pb-4">
                    <div className="flex items-center gap-2 text-sm text-gray-700">
                      <Gift size={16} className="text-blue-600" />
                      Min purchase: {formatPrice(offer.minPurchase)}
                    </div>
                    <div className="flex items-center gap-2 text-sm text-gray-700">
                      <Clock size={16} className="text-orange-600" />
                      {expired ? (
                        <span className="font-medium text-red-600">Offer expired</span>
                      ) : daysLeft <= 3 ? (
                        <span className="font-medium text-red-600">
                          Expires in {daysLeft} days
                        </span>
                      ) : (
                        <span>
                          Expires on {new Date(offer.expiresAt).toLocaleDateString()}
                        </span>
                      )}
                    </div>
                  </div>

                  <div className="space-y-3">
                    <div className="flex items-center gap-2">
                      <input
                        type="text"
                        value={offer.code}
                        readOnly
                        className="flex-1 rounded-lg border border-gray-300 bg-gray-100 px-3 py-2 font-mono text-sm"
                      />
                      <button
                        onClick={() => handleCopyCode(offer.code)}
                        disabled={expired}
                        className={`rounded-lg px-4 py-2 font-medium transition ${
                          expired
                            ? 'cursor-not-allowed bg-gray-300 text-gray-600'
                            : copiedCode === offer.code
                              ? 'bg-green-600 text-white'
                              : 'bg-blue-600 text-white hover:bg-blue-700'
                        }`}
                      >
                        {copiedCode === offer.code ? 'Copied!' : 'Copy'}
                      </button>
                    </div>

                    {!expired ? (
                      <Link
                        to={offer.categoryPath ?? '/products/search'}
                        className="block w-full rounded-lg bg-blue-600 py-2 text-center font-medium text-white transition hover:bg-blue-700"
                      >
                        Shop Now
                      </Link>
                    ) : null}
                  </div>
                </div>
              </div>
            );
          })}
        </div>

        <div className="mt-12 rounded-lg border border-blue-200 bg-blue-50 p-8 text-center">
          <h2 className="mb-4 text-2xl font-bold text-gray-900">Subscribe for More Offers</h2>
          <p className="mb-6 text-gray-700">Get exclusive deals and early access to sales.</p>
          <div className="mx-auto flex max-w-md gap-2">
            <input
              type="email"
              placeholder="Enter your email"
              className="flex-1 rounded-lg border border-gray-300 px-4 py-3"
            />
            <button className="rounded-lg bg-blue-600 px-8 py-3 font-medium text-white transition hover:bg-blue-700">
              Subscribe
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
