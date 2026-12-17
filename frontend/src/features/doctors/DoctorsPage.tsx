import { Button } from '../../components/ui/Button'
import { PageHeader } from '../../components/layout/PageHeader'

/** The list comes in the next step (TanStack Query). */
export function DoctorsPage() {
  return (
    <PageHeader
      title="Doctors"
      description="Patients can book only active doctors with a weekly schedule."
      actions={<Button>Add doctor</Button>}
    />
  )
}