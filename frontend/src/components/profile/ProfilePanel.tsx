import React, { useEffect, useMemo, useState } from 'react';
import { Check, Search, X } from 'lucide-react';
import api from '../../api/axios';
import { useAuth } from '../../context/AuthContext';

interface Skill {
  id: number;
  name: string;
}

const ProfilePanel: React.FC = () => {
  const { user, updateUser } = useAuth();
  const [name, setName] = useState(user?.fullName || '');
  const [email, setEmail] = useState(user?.email || '');
  const [company, setCompany] = useState(user?.company || '');
  const [skills, setSkills] = useState<Skill[]>([]);
  const [selectedSkillIds, setSelectedSkillIds] = useState<number[]>(user?.skills?.map(skill => skill.id) || []);
  const [query, setQuery] = useState('');
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  useEffect(() => {
    api.get<Skill[]>('/skills')
      .then(res => setSkills(res.data || []))
      .catch(() => setMessage({ type: 'error', text: 'Unable to load skills.' }));
  }, []);

  const selectedSkills = useMemo(
    () => skills.filter(skill => selectedSkillIds.includes(skill.id)),
    [skills, selectedSkillIds]
  );

  const filteredSkills = useMemo(() => {
    const normalized = query.trim().toLowerCase();
    return skills.filter(skill =>
      !selectedSkillIds.includes(skill.id) &&
      (!normalized || skill.name.toLowerCase().includes(normalized))
    );
  }, [skills, query, selectedSkillIds]);

  const toggleSkill = (skillId: number) => {
    setSelectedSkillIds(prev =>
      prev.includes(skillId) ? prev.filter(id => id !== skillId) : [...prev, skillId]
    );
  };

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!name.trim() || !email.trim()) {
      setMessage({ type: 'error', text: 'Name and email are required.' });
      return;
    }

    setSaving(true);
    setMessage(null);
    try {
      const res = await api.put('/users/profile', {
        name: name.trim(),
        email: email.trim(),
        company: company.trim(),
        skillIds: selectedSkillIds
      });
      updateUser(res.data);
      setMessage({ type: 'success', text: 'Profile synced.' });
    } catch (err: any) {
      setMessage({ type: 'error', text: err.response?.data?.message || err.response?.data?.error || 'Profile update failed.' });
    } finally {
      setSaving(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="w-[min(92vw,420px)] p-4 space-y-4">
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <label className="space-y-1">
          <span className="text-[10px] font-bold text-slate-400 uppercase">Name</span>
          <input
            value={name}
            onChange={event => setName(event.target.value)}
            className="w-full bg-slate-950 border border-slate-750 text-slate-100 text-xs rounded-lg p-2.5 outline-none focus:border-indigo-500"
          />
        </label>
        <label className="space-y-1">
          <span className="text-[10px] font-bold text-slate-400 uppercase">Email</span>
          <input
            type="email"
            value={email}
            onChange={event => setEmail(event.target.value)}
            className="w-full bg-slate-950 border border-slate-750 text-slate-100 text-xs rounded-lg p-2.5 outline-none focus:border-indigo-500"
          />
        </label>
        <label className="space-y-1 sm:col-span-2">
          <span className="text-[10px] font-bold text-slate-400 uppercase">Company</span>
          <input
            value={company}
            onChange={event => setCompany(event.target.value)}
            className="w-full bg-slate-950 border border-slate-750 text-slate-100 text-xs rounded-lg p-2.5 outline-none focus:border-indigo-500"
          />
        </label>
      </div>

      <div className="space-y-2">
        <span className="text-[10px] font-bold text-slate-400 uppercase">Skills</span>
        <div className="flex flex-wrap gap-1.5 min-h-8">
          {selectedSkills.map(skill => (
            <button
              type="button"
              key={skill.id}
              onClick={() => toggleSkill(skill.id)}
              className="inline-flex items-center gap-1 bg-indigo-500/15 text-indigo-300 border border-indigo-500/30 rounded-full px-2 py-1 text-[10px] font-semibold"
            >
              {skill.name}
              <X size={11} />
            </button>
          ))}
          {selectedSkills.length === 0 && <span className="text-[10px] text-slate-600 italic">No skills selected.</span>}
        </div>
        <div className="relative">
          <Search size={13} className="absolute left-2.5 top-2.5 text-slate-500" />
          <input
            value={query}
            onChange={event => setQuery(event.target.value)}
            placeholder="Search skills..."
            className="w-full bg-slate-950 border border-slate-750 text-slate-100 text-xs rounded-lg pl-8 pr-3 py-2.5 outline-none focus:border-indigo-500"
          />
        </div>
        <div className="max-h-36 overflow-y-auto rounded-lg border border-slate-800 bg-slate-950/70 p-1">
          {filteredSkills.map(skill => (
            <button
              type="button"
              key={skill.id}
              onClick={() => toggleSkill(skill.id)}
              className="w-full flex items-center justify-between px-2.5 py-2 text-xs text-slate-300 hover:bg-slate-850 rounded-md"
            >
              {skill.name}
              <Check size={13} className="text-slate-600" />
            </button>
          ))}
          {filteredSkills.length === 0 && <div className="px-2.5 py-3 text-[10px] text-slate-600 text-center">No matching skills.</div>}
        </div>
      </div>

      {message && (
        <div className={`rounded-lg border px-3 py-2 text-[11px] ${
          message.type === 'success'
            ? 'bg-emerald-500/10 border-emerald-500/20 text-emerald-300'
            : 'bg-red-500/10 border-red-500/20 text-red-300'
        }`}>
          {message.text}
        </div>
      )}

      <button
        type="submit"
        disabled={saving}
        className="w-full bg-indigo-600 hover:bg-indigo-500 disabled:opacity-50 text-white rounded-lg py-2.5 text-xs font-bold transition-colors"
      >
        {saving ? 'Syncing...' : 'Save Profile'}
      </button>
    </form>
  );
};

export default ProfilePanel;
