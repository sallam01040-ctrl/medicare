import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { apiRequest, tokenStorage } from '../api/client';
import { I18nProvider, useI18n } from '../i18n/I18nContext';
import { ThemeProvider, useTheme } from '../theme/ThemeContext';
import { StatusBadge } from '../components/UiPrimitives';
import { AdminDashboardPage } from '../pages/AdminPages';
import { DoctorDashboardPage } from '../pages/DoctorPages';
import { DoctorsPublicPage } from '../pages/DoctorsPublicPage';
import { PatientDashboardPage } from '../pages/PatientPages';
import { AuthProvider } from '../auth/AuthContext';

function ControlsProbe() {
  const { lang, dir, t, setLang } = useI18n();
  const { theme, setTheme } = useTheme();
  return (
    <div>
      <span data-testid="lang">{lang}</span>
      <span data-testid="dir">{dir}</span>
      <span data-testid="label">{t.nav.findDoctors}</span>
      <span data-testid="theme">{theme}</span>
      <button onClick={() => setLang('ar')}>Switch AR</button>
      <button onClick={() => setTheme('dark')}>Switch Dark</button>
      <StatusBadge value="CONFIRMED" />
    </div>
  );
}

describe('MediCare Web Core Infrastructure & Pages', () => {
  it('switches language and updates RTL direction and Arabic labels', () => {
    render(
      <ThemeProvider>
        <I18nProvider>
          <ControlsProbe />
        </I18nProvider>
      </ThemeProvider>,
    );

    expect(screen.getByTestId('lang')).toHaveTextContent('en');
    expect(screen.getByTestId('dir')).toHaveTextContent('ltr');
    expect(document.documentElement.dir).toBe('ltr');
    expect(screen.getByText('Confirmed')).toBeInTheDocument();

    fireEvent.click(screen.getByText('Switch AR'));
    expect(screen.getByTestId('lang')).toHaveTextContent('ar');
    expect(screen.getByTestId('dir')).toHaveTextContent('rtl');
    expect(document.documentElement.dir).toBe('rtl');
    expect(screen.getByTestId('label')).toHaveTextContent('البحث عن الأطباء');
    expect(screen.getByText('مؤكد')).toBeInTheDocument();

    fireEvent.click(screen.getByText('Switch Dark'));
    expect(document.documentElement.classList.contains('dark')).toBe(true);
  });

  it('refreshes access token once on 401 and retries original request', async () => {
    tokenStorage.setTokens('expired-access', 'valid-refresh');

    const fetchMock = vi
      .fn()
      .mockResolvedValueOnce(
        new Response(JSON.stringify({ status: 401, code: 'UNAUTHORIZED', detail: 'Expired' }), {
          status: 401,
          headers: { 'Content-Type': 'application/problem+json' },
        }),
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            accessToken: 'new-access',
            refreshToken: 'new-refresh',
            expiresInSeconds: 900,
            user: { id: 'u1', email: 'a@b.com', role: 'PATIENT' },
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } },
        ),
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify({ ok: true }), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        }),
      );

    vi.stubGlobal('fetch', fetchMock);

    const res = await apiRequest<{ ok: boolean }>('/api/v1/users/me');
    await waitFor(() => expect(res.ok).toBe(true));
    expect(tokenStorage.getAccessToken()).toBe('new-access');
    expect(tokenStorage.getRefreshToken()).toBe('new-refresh');
    expect(fetchMock).toHaveBeenCalledTimes(3);

    vi.unstubAllGlobals();
  });

  it('renders public doctors list and admin dashboard metrics from API responses', async () => {
    const fetchMock = vi.fn((url: string) => {
      if (url.includes('/api/v1/specialties')) {
        return Promise.resolve(
          new Response(
            JSON.stringify([
              {
                id: 's1',
                nameEn: 'Cardiology',
                nameAr: 'أمراض القلب',
                descriptionEn: null,
                descriptionAr: null,
                active: true,
                createdAt: '2026-12-01T00:00:00Z',
              },
            ]),
            { status: 200 },
          ),
        );
      }
      if (url.includes('/api/v1/doctors')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              content: [
                {
                  id: 'd1',
                  fullName: 'Dr. Karim El-Sayed',
                  clinicName: 'Nile Heart Clinic',
                  clinicAddress: 'Cairo',
                  specialtyId: 's1',
                  specialtyNameEn: 'Cardiology',
                  specialtyNameAr: 'أمراض القلب',
                  yearsOfExperience: 14,
                  consultationFee: 650,
                  approvalStatus: 'APPROVED',
                  timeZone: 'Africa/Cairo',
                  slotDurationMinutes: 30,
                  hasPhoto: false,
                  averageRating: 4.9,
                  totalReviews: 12,
                },
              ],
              page: 0,
              size: 9,
              totalElements: 1,
              totalPages: 1,
            }),
            { status: 200 },
          ),
        );
      }
      if (url.includes('/api/v1/admin/dashboard')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              totalUsers: 18,
              totalPatients: 10,
              totalDoctors: 7,
              approvedDoctors: 6,
              pendingDoctors: 1,
              rejectedDoctors: 0,
              totalAppointments: 25,
              activeSpecialties: 8,
              appointmentsByStatus: { PENDING: 4, CONFIRMED: 8, COMPLETED: 13 },
              monthlyUserGrowth: [{ month: '2026-12', patients: 10, doctors: 7, admins: 1 }],
              dailyAppointmentActivity: [{ date: '2026-12-10', count: 5 }],
            }),
            { status: 200 },
          ),
        );
      }
      return Promise.resolve(new Response('{}', { status: 404 }));
    });
    vi.stubGlobal('fetch', fetchMock);

    render(
      <MemoryRouter>
        <ThemeProvider>
          <I18nProvider>
            <DoctorsPublicPage />
            <AdminDashboardPage />
          </I18nProvider>
        </ThemeProvider>
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText('Dr. Karim El-Sayed')).toBeInTheDocument());
    expect(screen.getByText(/650 EGP/)).toBeInTheDocument();
    await waitFor(() => expect(screen.getByText('25')).toBeInTheDocument());
    expect(screen.getByText('2026-12')).toBeInTheDocument();

    vi.unstubAllGlobals();
  });

  it('renders patient dashboard with severe allergy warning and doctor workspace summary', async () => {
    tokenStorage.clear();
    const fetchMock = vi.fn((url: string) => {
      if (url.includes('/api/v1/appointments')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              content: [
                {
                  id: 'a1',
                  patientId: 'p1',
                  patientName: 'Ahmed Samir',
                  doctorId: 'd1',
                  doctorName: 'Dr. Karim El-Sayed',
                  specialtyNameEn: 'Cardiology',
                  specialtyNameAr: 'أمراض القلب',
                  clinicName: 'Nile Heart Clinic',
                  doctorTimeZone: 'Africa/Cairo',
                  consultationFee: 650,
                  startAt: '2026-12-20T09:00:00Z',
                  endAt: '2026-12-20T09:30:00Z',
                  status: 'CONFIRMED',
                  reason: 'Annual cardiac check',
                  hasVisitNote: false,
                  hasReview: false,
                  createdAt: '2026-12-10T09:00:00Z',
                },
              ],
              page: 0,
              size: 5,
              totalElements: 1,
              totalPages: 1,
            }),
            { status: 200 },
          ),
        );
      }
      if (url.includes('/api/v1/patients/me/medications')) {
        return Promise.resolve(
          new Response(JSON.stringify([{ id: 'm1', name: 'Amlodipine', active: true }]), { status: 200 }),
        );
      }
      if (url.includes('/api/v1/patients/me/conditions')) {
        return Promise.resolve(
          new Response(JSON.stringify([{ id: 'c1', name: 'Hypertension', status: 'MANAGED' }]), { status: 200 }),
        );
      }
      if (url.includes('/api/v1/patients/me/allergies')) {
        return Promise.resolve(
          new Response(
            JSON.stringify([{ id: 'al1', substance: 'Penicillin', severity: 'SEVERE' }]),
            { status: 200 },
          ),
        );
      }
      if (url.includes('/api/v1/doctors/me')) {
        return Promise.resolve(
          new Response(
            JSON.stringify({
              id: 'd1',
              fullName: 'Dr. Karim El-Sayed',
              specialtyNameEn: 'Cardiology',
              specialtyNameAr: 'أمراض القلب',
              approvalStatus: 'APPROVED',
              averageRating: 4.9,
              totalReviews: 8,
            }),
            { status: 200 },
          ),
        );
      }
      return Promise.resolve(new Response('{}', { status: 404 }));
    });
    vi.stubGlobal('fetch', fetchMock);

    render(
      <MemoryRouter>
        <ThemeProvider>
          <I18nProvider>
            <AuthProvider>
              <PatientDashboardPage />
              <DoctorDashboardPage />
            </AuthProvider>
          </I18nProvider>
        </ThemeProvider>
      </MemoryRouter>,
    );

    await waitFor(() => expect(screen.getByText(/Penicillin/)).toBeInTheDocument());
    expect(screen.getByText('4.9')).toBeInTheDocument();

    vi.unstubAllGlobals();
  });
});
