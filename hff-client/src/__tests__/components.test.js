import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import BarChart from 'components/BarChart';
import RestaurantCard from 'components/RestaurantCard';
import VegMark from 'components/VegMark';

describe('small components', () => {
  it('labels veg and non-veg marks for screen readers', () => {
    render(
      <>
        <VegMark veg />
        <VegMark veg={false} />
      </>,
    );
    expect(screen.getByLabelText('Vegetarian')).toBeInTheDocument();
    expect(screen.getByLabelText('Non-vegetarian')).toBeInTheDocument();
  });

  it('shows open state, hours and links to the restaurant', () => {
    const restaurant = {
      id: 'r1',
      name: 'Biryani Bliss',
      category: 'Biryani',
      address: { city: 'Bengaluru' },
      open: true,
      opensAt: '00:00',
      closesAt: '00:00',
    };
    render(
      <MemoryRouter>
        <RestaurantCard restaurant={restaurant} />
      </MemoryRouter>,
    );
    expect(screen.getByText('Biryani Bliss')).toBeInTheDocument();
    expect(screen.getByText('Open')).toBeInTheDocument();
    expect(screen.getByText('Open 24 hours')).toBeInTheDocument();
    expect(screen.getByRole('link')).toHaveAttribute('href', '/restaurants/r1');
  });

  it('renders one bar per data point', () => {
    const { container } = render(
      <BarChart
        data={[
          { label: 'Mon', value: 1 },
          { label: 'Tue', value: 3 },
        ]}
      />,
    );
    expect(container.querySelectorAll('rect')).toHaveLength(2);
  });
});
