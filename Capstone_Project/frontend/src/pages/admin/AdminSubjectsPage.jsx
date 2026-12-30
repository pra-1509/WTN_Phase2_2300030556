import React, { useEffect, useState } from 'react';
import { BookOpen, Plus, FolderTree } from 'lucide-react';
import { questionApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import { getApiError } from '../../api/client';
import { Card, PageHeader, Button, Input, Select, Badge, Modal, EmptyState } from '../../components/UI';

export default function AdminSubjectsPage() {
  const toast = useToast();
  const [subjects, setSubjects] = useState([]);
  const [categories, setCategories] = useState([]);
  const [subjectModal, setSubjectModal] = useState(false);
  const [catModal, setCatModal] = useState(false);
  const [subForm, setSubForm] = useState({ name: '', code: '' });
  const [catForm, setCatForm] = useState({ name: '', subjectId: '' });

  const load = () => {
    Promise.all([questionApi.listSubjects(), questionApi.listCategories()])
      .then(([s, c]) => {
        setSubjects(s);
        setCategories(c);
        if (s.length && !catForm.subjectId) setCatForm((f) => ({ ...f, subjectId: s[0].id }));
      })
      .catch((err) => toast.error(getApiError(err)));
  };

  useEffect(load, []);

  const createSubject = async (e) => {
    e.preventDefault();
    try {
      await questionApi.createSubject(subForm);
      toast.success('Subject created');
      setSubForm({ name: '', code: '' });
      setSubjectModal(false);
      load();
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  const createCategory = async (e) => {
    e.preventDefault();
    try {
      await questionApi.createCategory(catForm);
      toast.success('Category created');
      setCatForm((f) => ({ ...f, name: '' }));
      setCatModal(false);
      load();
    } catch (err) {
      toast.error(getApiError(err));
    }
  };

  return (
    <div>
      <PageHeader
        title="Subjects & Categories"
        description="Organize your curriculum structure for question banks, examinations, and adaptive practice."
        actions={
          <>
            <Button variant="outline" onClick={() => setCatModal(true)} disabled={!subjects.length}>
              <FolderTree className="h-4 w-4" /> Add Category
            </Button>
            <Button onClick={() => setSubjectModal(true)}>
              <Plus className="h-4 w-4" /> Add Subject
            </Button>
          </>
        }
      />

      {subjects.length === 0 ? (
        <EmptyState
          icon={BookOpen}
          title="No subjects yet"
          description="Create your first subject so faculty can build question banks and schedule exams."
          action={<Button onClick={() => setSubjectModal(true)}><Plus className="h-4 w-4" /> Create Subject</Button>}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {subjects.map((subject) => {
            const subCats = categories.filter((c) => c.subjectId === subject.id);
            return (
              <Card key={subject.id} className="p-5 space-y-3">
                <div className="flex items-start justify-between">
                  <div>
                    <Badge variant="indigo">{subject.code}</Badge>
                    <h3 className="mt-2 text-base font-semibold">{subject.name}</h3>
                  </div>
                  <Badge variant={subject.active ? 'emerald' : 'slate'}>
                    {subject.active ? 'Active' : 'Inactive'}
                  </Badge>
                </div>
                <div>
                  <p className="text-xs font-medium text-slate-500 mb-2">Categories ({subCats.length})</p>
                  <div className="flex flex-wrap gap-1.5">
                    {subCats.length > 0 ? (
                      subCats.map((c) => <Badge key={c.id} variant="slate">{c.name}</Badge>)
                    ) : (
                      <span className="text-xs text-slate-400">No categories added</span>
                    )}
                  </div>
                </div>
              </Card>
            );
          })}
        </div>
      )}

      <Modal open={subjectModal} onClose={() => setSubjectModal(false)} title="Create Subject" maxWidth="max-w-md">
        <form onSubmit={createSubject} className="space-y-4">
          <Input label="Subject name" required placeholder="Data Structures & Algorithms" value={subForm.name} onChange={(e) => setSubForm({ ...subForm, name: e.target.value })} />
          <Input label="Subject code" required placeholder="CS201" value={subForm.code} onChange={(e) => setSubForm({ ...subForm, code: e.target.value })} />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setSubjectModal(false)}>Cancel</Button>
            <Button type="submit">Save Subject</Button>
          </div>
        </form>
      </Modal>

      <Modal open={catModal} onClose={() => setCatModal(false)} title="Create Category" maxWidth="max-w-md">
        <form onSubmit={createCategory} className="space-y-4">
          <Select label="Subject" value={catForm.subjectId} onChange={(e) => setCatForm({ ...catForm, subjectId: e.target.value })}>
            {subjects.map((s) => <option key={s.id} value={s.id}>{s.code} — {s.name}</option>)}
          </Select>
          <Input label="Category name" required placeholder="Dynamic Programming" value={catForm.name} onChange={(e) => setCatForm({ ...catForm, name: e.target.value })} />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="outline" onClick={() => setCatModal(false)}>Cancel</Button>
            <Button type="submit">Save Category</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
